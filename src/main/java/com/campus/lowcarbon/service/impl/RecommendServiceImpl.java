package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.FavoriteDao;
import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.ItemViewDao;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.Recommendation;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.service.RecommendService;
import com.campus.lowcarbon.util.Validator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class RecommendServiceImpl implements RecommendService {

    private static final int FAVORITE_WEIGHT = 1;
    private static final int COMPLETED_WEIGHT = 2;
    private static final int VIEW_WEIGHT = 1;
    private static final int MAX_VIEW_WEIGHT = 3;
    private static final int CATEGORY_FACTOR = 3;
    private static final int TAG_FACTOR = 2;
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 50;

    private final FavoriteDao favoriteDao;
    private final FlowRecordDao flowRecordDao;
    private final ItemViewDao itemViewDao;
    private final ItemDao itemDao;

    public RecommendServiceImpl(FavoriteDao favoriteDao, FlowRecordDao flowRecordDao,
                                ItemViewDao itemViewDao, ItemDao itemDao) {
        this.favoriteDao = favoriteDao;
        this.flowRecordDao = flowRecordDao;
        this.itemViewDao = itemViewDao;
        this.itemDao = itemDao;
    }

    @Override
    public List<Recommendation> recommend(long userId, int limit) {
        if (userId <= 0) {
            throw new ValidationException("用户不存在");
        }
        int size = Math.max(MIN_LIMIT, Math.min(limit, MAX_LIMIT));
        Profile profile = collectProfile(userId);
        if (profile.history().isEmpty()) {
            return List.of();
        }
        List<ScoredItem> scored = new ArrayList<>();
        for (Item candidate : itemDao.search(new ItemSearchCriteria())) {
            if (candidate.getOwnerId() == userId || profile.history().contains(candidate.getId())) {
                continue;
            }
            long score = profile.categoryWeights().getOrDefault(candidate.getCategoryId(), 0)
                    * (long) CATEGORY_FACTOR;
            List<MatchedTag> matchedTags = matchedTags(candidate, profile.tagWeights());
            for (MatchedTag tag : matchedTags) {
                score += tag.weight() * (long) TAG_FACTOR;
            }
            if (score > 0) {
                scored.add(new ScoredItem(candidate, score, explain(candidate, profile, matchedTags)));
            }
        }
        scored.sort(this::compare);
        return scored.stream().limit(size)
                .map(item -> new Recommendation(item.item(), item.score(), item.reason()))
                .toList();
    }

    private Profile collectProfile(long userId) {
        Map<Source, Map<Long, Integer>> weightsBySource = new EnumMap<>(Source.class);
        for (Source source : Source.values()) {
            weightsBySource.put(source, new HashMap<>());
        }
        for (Long itemId : favoriteDao.listItemIdsByUser(userId)) {
            addWeight(weightsBySource.get(Source.FAVORITE), itemId, FAVORITE_WEIGHT);
        }
        addCompleted(weightsBySource.get(Source.COMPLETED), flowRecordDao.listByBuyer(userId));
        addCompleted(weightsBySource.get(Source.COMPLETED), flowRecordDao.listBySeller(userId));
        for (ItemViewDao.ViewedItem view : itemViewDao.listByUser(userId)) {
            addWeight(weightsBySource.get(Source.VIEW), view.itemId(),
                    Math.min(view.viewCount(), MAX_VIEW_WEIGHT) * VIEW_WEIGHT);
        }

        Set<Long> history = new HashSet<>();
        Map<Long, Integer> categoryWeights = new HashMap<>();
        Map<String, Integer> tagWeights = new HashMap<>();
        Map<Long, Map<Source, Integer>> categorySources = new HashMap<>();
        for (Source source : Source.values()) {
            for (Map.Entry<Long, Integer> entry : weightsBySource.get(source).entrySet()) {
                Item historyItem = itemDao.findById(entry.getKey()).orElse(null);
                // WHY: 卖方成交物品的所有者就是卖方，按 owner 过滤会丢掉卖方成交信号。
                if (historyItem == null
                        || (source != Source.COMPLETED && historyItem.getOwnerId() == userId)) {
                    continue;
                }
                history.add(historyItem.getId());
                int weight = entry.getValue();
                categoryWeights.merge(historyItem.getCategoryId(), weight, Integer::sum);
                categorySources.computeIfAbsent(historyItem.getCategoryId(),
                                key -> new EnumMap<>(Source.class))
                        .merge(source, weight, Integer::sum);
                for (String tag : splitTags(historyItem.getTags())) {
                    tagWeights.merge(tag, weight, Integer::sum);
                }
            }
        }
        return new Profile(history, categoryWeights, tagWeights, categorySources);
    }

    private void addWeight(Map<Long, Integer> weights, Long itemId, int weight) {
        if (itemId == null || itemId <= 0) {
            return;
        }
        weights.merge(itemId, weight, Integer::sum);
    }

    private void addCompleted(Map<Long, Integer> weights, List<FlowRecord> records) {
        for (FlowRecord record : records) {
            if (record.getStatus() == FlowStatus.COMPLETED) {
                addWeight(weights, record.getItemId(), COMPLETED_WEIGHT);
            }
        }
    }

    private List<MatchedTag> matchedTags(Item candidate, Map<String, Integer> tagWeights) {
        List<MatchedTag> matched = new ArrayList<>();
        for (String tag : splitTags(candidate.getTags())) {
            int weight = tagWeights.getOrDefault(tag, 0);
            if (weight > 0) {
                matched.add(new MatchedTag(tag, weight));
            }
        }
        matched.sort(Comparator.comparingInt(MatchedTag::weight).reversed()
                .thenComparing(MatchedTag::tag));
        return matched;
    }

    private String explain(Item candidate, Profile profile, List<MatchedTag> matchedTags) {
        List<String> parts = new ArrayList<>();
        int categoryWeight = profile.categoryWeights().getOrDefault(candidate.getCategoryId(), 0);
        if (categoryWeight > 0) {
            Source source = strongestSource(profile.categorySources().get(candidate.getCategoryId()));
            String action = switch (source) {
                case VIEW -> "浏览过";
                case FAVORITE -> "收藏过";
                case COMPLETED -> "成交过";
            };
            String categoryName = candidate.getCategoryName() == null
                    ? "同类物品" : "「" + candidate.getCategoryName() + "」";
            parts.add("你" + action + "同类物品" + categoryName);
        }
        if (!matchedTags.isEmpty()) {
            parts.add("标签匹配：" + matchedTags.stream().limit(2)
                    .map(MatchedTag::tag).collect(Collectors.joining("、")));
        }
        return String.join("；", parts);
    }

    private Source strongestSource(Map<Source, Integer> weights) {
        if (weights == null || weights.isEmpty()) {
            return Source.VIEW;
        }
        return weights.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(Source.VIEW);
    }

    private int compare(ScoredItem left, ScoredItem right) {
        int byScore = Long.compare(right.score(), left.score());
        if (byScore != 0) {
            return byScore;
        }
        LocalDateTime leftTime = left.item().getCreatedAt();
        LocalDateTime rightTime = right.item().getCreatedAt();
        if (leftTime != null && rightTime != null) {
            int byTime = rightTime.compareTo(leftTime);
            if (byTime != 0) {
                return byTime;
            }
        } else if (leftTime != null) {
            return -1;
        } else if (rightTime != null) {
            return 1;
        }
        return Long.compare(right.item().getId(), left.item().getId());
    }

    static List<String> splitTags(String tags) {
        return Validator.splitTags(tags).stream()
                .map(tag -> tag.toLowerCase(Locale.ROOT))
                .toList();
    }

    private enum Source {
        VIEW, FAVORITE, COMPLETED
    }

    private record Profile(Set<Long> history,
                           Map<Long, Integer> categoryWeights,
                           Map<String, Integer> tagWeights,
                           Map<Long, Map<Source, Integer>> categorySources) {
    }

    private record MatchedTag(String tag, int weight) {
    }

    private record ScoredItem(Item item, long score, String reason) {
    }
}
