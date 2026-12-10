package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.AppConfig;

import java.util.List;
import java.util.Optional;

public interface ConfigDao {

    Optional<String> get(String key);

    void set(String key, String value, String description);

    List<AppConfig> findAll();
}
