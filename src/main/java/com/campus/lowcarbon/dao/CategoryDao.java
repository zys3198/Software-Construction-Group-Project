package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryDao {

    List<Category> findAll(boolean activeOnly);

    Optional<Category> findById(long id);

    Optional<Category> findByName(String name);

    long insert(Category category);

    void update(Category category);

    void delete(long id);

    boolean isReferenced(long id);
}
