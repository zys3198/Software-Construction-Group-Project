package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.util.DateUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryDao extends BaseDao implements CategoryDao {

    private static final String BASE_SELECT = "SELECT id, name, description, co2_factor, "
            + "status, created_at FROM category";

    private Category map(ResultSet resultSet) throws SQLException {
        Category category = new Category();
        category.setId(resultSet.getLong("id"));
        category.setName(resultSet.getString("name"));
        category.setDescription(resultSet.getString("description"));
        category.setCo2Factor(resultSet.getDouble("co2_factor"));
        category.setStatus(CategoryStatus.fromDb(resultSet.getString("status")));
        category.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        return category;
    }

    @Override
    public List<Category> findAll(boolean activeOnly) {
        String sql = BASE_SELECT + (activeOnly ? " WHERE status = 'ACTIVE'" : "") + " ORDER BY id";
        return queryList(sql, this::map);
    }

    @Override
    public Optional<Category> findById(long id) {
        return Optional.ofNullable(queryOne(BASE_SELECT + " WHERE id = ?", this::map, id));
    }

    @Override
    public Optional<Category> findByName(String name) {
        return Optional.ofNullable(queryOne(BASE_SELECT + " WHERE name = ?", this::map, name));
    }

    @Override
    public long insert(Category category) {
        return insert("INSERT INTO category (name, description, co2_factor, status, created_at) "
                        + "VALUES (?, ?, ?, ?, ?)",
                category.getName(), category.getDescription(), category.getCo2Factor(),
                category.getStatus(), DateUtil.nowText());
    }

    @Override
    public void update(Category category) {
        update("UPDATE category SET name = ?, description = ?, co2_factor = ?, status = ? WHERE id = ?",
                category.getName(), category.getDescription(), category.getCo2Factor(),
                category.getStatus(), category.getId());
    }

    @Override
    public void delete(long id) {
        update("DELETE FROM category WHERE id = ?", id);
    }

    @Override
    public boolean isReferenced(long id) {
        return queryLong("SELECT COUNT(*) FROM item WHERE category_id = ?", id) > 0;
    }
}
