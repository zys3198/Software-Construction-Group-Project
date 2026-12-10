package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.enums.ItemSort;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.util.DateUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcItemDao extends BaseDao implements ItemDao {

    private static final String BASE_SELECT = "SELECT i.id, i.owner_id, u.username AS owner_name, "
            + "u.credit_score AS owner_credit, i.category_id, c.name AS category_name, i.title, "
            + "i.description, i.price, i.trade_mode, i.status, i.tags, i.image_path, "
            + "i.off_shelf_reason, i.created_at, i.updated_at "
            + "FROM item i JOIN user u ON u.id = i.owner_id "
            + "JOIN category c ON c.id = i.category_id";

    private Item map(ResultSet resultSet) throws SQLException {
        Item item = new Item();
        item.setId(resultSet.getLong("id"));
        item.setOwnerId(resultSet.getLong("owner_id"));
        item.setOwnerName(resultSet.getString("owner_name"));
        item.setOwnerCredit(resultSet.getInt("owner_credit"));
        item.setCategoryId(resultSet.getLong("category_id"));
        item.setCategoryName(resultSet.getString("category_name"));
        item.setTitle(resultSet.getString("title"));
        item.setDescription(resultSet.getString("description"));
        item.setPrice(resultSet.getDouble("price"));
        item.setTradeMode(TradeMode.fromDb(resultSet.getString("trade_mode")));
        item.setStatus(ItemStatus.fromDb(resultSet.getString("status")));
        item.setTags(resultSet.getString("tags"));
        item.setImagePath(resultSet.getString("image_path"));
        item.setOffShelfReason(resultSet.getString("off_shelf_reason"));
        item.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        item.setUpdatedAt(DateUtil.parse(resultSet.getString("updated_at")));
        return item;
    }

    @Override
    public long insert(Item item) {
        return insert("INSERT INTO item (owner_id, category_id, title, description, price, "
                        + "trade_mode, status, tags, image_path, off_shelf_reason, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                item.getOwnerId(), item.getCategoryId(), item.getTitle(), item.getDescription(),
                item.getPrice(), item.getTradeMode(), item.getStatus(), item.getTags(),
                item.getImagePath(), item.getOffShelfReason(), DateUtil.nowText(), null);
    }

    @Override
    public void update(Item item) {
        update("UPDATE item SET category_id = ?, title = ?, description = ?, price = ?, "
                        + "trade_mode = ?, tags = ?, image_path = ?, updated_at = ? WHERE id = ?",
                item.getCategoryId(), item.getTitle(), item.getDescription(), item.getPrice(),
                item.getTradeMode(), item.getTags(), item.getImagePath(), DateUtil.nowText(),
                item.getId());
    }

    @Override
    public Optional<Item> findById(long id) {
        return Optional.ofNullable(queryOne(BASE_SELECT + " WHERE i.id = ?", this::map, id));
    }

    @Override
    public List<Item> search(ItemSearchCriteria criteria) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE i.status = 'ON_SALE'");
        List<Object> params = new ArrayList<>();
        appendKeyword(sql, params, criteria.getKeyword());
        if (criteria.getCategoryId() != null) {
            sql.append(" AND i.category_id = ?");
            params.add(criteria.getCategoryId());
        }
        if (criteria.getMinPrice() != null) {
            sql.append(" AND i.price >= ?");
            params.add(criteria.getMinPrice());
        }
        if (criteria.getMaxPrice() != null) {
            sql.append(" AND i.price <= ?");
            params.add(criteria.getMaxPrice());
        }
        sql.append(" ORDER BY ").append(orderBy(criteria.getSort()));
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public List<Item> listByOwner(long ownerId, ItemStatus status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE i.owner_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);
        if (status != null) {
            sql.append(" AND i.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY i.created_at DESC, i.id DESC");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public List<Item> listAll(String keyword, ItemStatus status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        appendKeyword(sql, params, keyword);
        if (status != null) {
            sql.append(" AND i.status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY i.created_at DESC, i.id DESC");
        return queryList(sql.toString(), this::map, params.toArray());
    }

    @Override
    public List<Item> listFavoriteItems(long userId) {
        String sql = BASE_SELECT + " JOIN favorite f ON f.item_id = i.id "
                + "WHERE f.user_id = ? ORDER BY f.created_at DESC, i.id DESC";
        return queryList(sql, this::map, userId);
    }

    @Override
    public void updateStatus(long itemId, ItemStatus status, String reason) {
        update("UPDATE item SET status = ?, off_shelf_reason = ?, updated_at = ? WHERE id = ?",
                status, reason, DateUtil.nowText(), itemId);
    }

    @Override
    public long countByOwner(long ownerId) {
        return queryLong("SELECT COUNT(*) FROM item WHERE owner_id = ?", ownerId);
    }

    @Override
    public long countByOwnerAndStatus(long ownerId, ItemStatus status) {
        return queryLong("SELECT COUNT(*) FROM item WHERE owner_id = ? AND status = ?",
                ownerId, status);
    }

    @Override
    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM item");
    }

    @Override
    public List<StatsRow> publishStatsByCategory(Long ownerId) {
        StringBuilder sql = new StringBuilder(
                "SELECT c.name AS category_name, COUNT(i.id) AS publish_count "
                        + "FROM category c LEFT JOIN item i ON i.category_id = c.id");
        List<Object> params = new ArrayList<>();
        if (ownerId != null) {
            sql.append(" AND i.owner_id = ?");
            params.add(ownerId);
        }
        sql.append(" GROUP BY c.id, c.name ORDER BY c.id");
        return queryList(sql.toString(), resultSet -> new StatsRow(
                null,
                resultSet.getString("category_name"),
                resultSet.getLong("publish_count"),
                0, 0, 0, 0, 0, null), params.toArray());
    }

    private void appendKeyword(StringBuilder sql, List<Object> params, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return;
        }
        String pattern = "%" + keyword.trim() + "%";
        sql.append(" AND (i.title LIKE ? OR i.description LIKE ? OR i.tags LIKE ?)");
        params.add(pattern);
        params.add(pattern);
        params.add(pattern);
    }

    private String orderBy(ItemSort sort) {
        if (sort == ItemSort.PRICE_ASC) {
            return "i.price ASC, i.id DESC";
        }
        if (sort == ItemSort.PRICE_DESC) {
            return "i.price DESC, i.id DESC";
        }
        return "i.created_at DESC, i.id DESC";
    }
}
