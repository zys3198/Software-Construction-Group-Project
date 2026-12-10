package com.campus.lowcarbon.util;

import com.campus.lowcarbon.exception.ValidationException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 统一的输入校验。业务层与界面层共用，业务层始终做最后一道校验。
 */
public final class Validator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{3,20}$");
    private static final Pattern HAS_LETTER = Pattern.compile(".*[A-Za-z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*[0-9].*");
    private static final Pattern TAG_SEPARATOR = Pattern.compile("[,，、;；\\s]+");

    private Validator() {
    }

    public static void validateUsername(String username) {
        if (username == null || !USERNAME.matcher(username).matches()) {
            throw new ValidationException("用户名必须为 3—20 位字母、数字或下划线");
        }
    }

    public static void validatePassword(String password) {
        if (password == null || password.length() < 6) {
            throw new ValidationException("密码不能少于 6 位");
        }
        if (password.length() > 50) {
            throw new ValidationException("密码不能超过 50 位");
        }
        if (!HAS_LETTER.matcher(password).matches() || !HAS_DIGIT.matcher(password).matches()) {
            throw new ValidationException("密码必须同时包含字母和数字");
        }
    }

    public static void validateTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new ValidationException("物品名称不能为空");
        }
        if (title.length() > 50) {
            throw new ValidationException("物品名称不能超过 50 个字");
        }
    }

    public static void validateDescription(String description) {
        if (description != null && description.length() > 500) {
            throw new ValidationException("物品描述不能超过 500 个字");
        }
    }

    public static List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String part : TAG_SEPARATOR.split(tags.trim())) {
            String tag = part.trim();
            if (!tag.isEmpty()) {
                result.add(tag);
            }
        }
        return List.copyOf(result);
    }

    public static String normalizeTags(String tags) {
        List<String> parts = splitTags(tags);
        if (parts.isEmpty()) {
            return null;
        }
        List<String> result = new ArrayList<>();
        for (String tag : parts) {
            if (tag.length() > 20) {
                throw new ValidationException("单个标签不能超过 20 个字");
            }
            result.add(tag);
        }
        if (result.size() > 5) {
            throw new ValidationException("标签最多 5 个");
        }
        return String.join(",", result);
    }

    public static double parsePrice(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        try {
            double price = Double.parseDouble(text.trim());
            validatePrice(price);
            return price;
        } catch (NumberFormatException e) {
            throw new ValidationException("价格必须是数字");
        }
    }

    public static void validatePrice(double price) {
        if (price < 0) {
            throw new ValidationException("价格不能为负数");
        }
        if (Double.isNaN(price) || Double.isInfinite(price)) {
            throw new ValidationException("价格必须是有效数字");
        }
    }

    public static void validateMessage(String message) {
        if (message != null && message.length() > 300) {
            throw new ValidationException("意向留言不能超过 300 个字");
        }
    }

    public static void validateRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("评分必须在 1—5 之间");
        }
    }

    public static void validateComment(String comment) {
        if (comment != null && comment.length() > 200) {
            throw new ValidationException("评价内容不能超过 200 个字");
        }
    }

    public static void validateCategoryName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("类别名称不能为空");
        }
        if (name.length() > 30) {
            throw new ValidationException("类别名称不能超过 30 个字");
        }
    }

    public static void validateCo2Factor(double factor) {
        if (factor < 0 || Double.isNaN(factor) || Double.isInfinite(factor)) {
            throw new ValidationException("低碳系数必须是非负数字");
        }
    }

    public static Double parseOptionalMoney(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            double value = Double.parseDouble(text.trim());
            if (value < 0 || Double.isNaN(value) || Double.isInfinite(value)) {
                throw new ValidationException("价格区间必须是非负数字");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("价格区间必须是数字");
        }
    }
}
