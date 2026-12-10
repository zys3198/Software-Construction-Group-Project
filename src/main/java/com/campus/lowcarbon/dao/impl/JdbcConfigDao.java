package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.ConfigDao;
import com.campus.lowcarbon.model.entity.AppConfig;
import com.campus.lowcarbon.util.DateUtil;

import java.util.List;
import java.util.Optional;

public class JdbcConfigDao extends BaseDao implements ConfigDao {

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(
                queryString("SELECT value FROM app_config WHERE \"key\" = ?", key));
    }

    @Override
    public void set(String key, String value, String description) {
        update("INSERT INTO app_config (\"key\", value, description, updated_at) VALUES (?, ?, ?, ?) "
                        + "ON CONFLICT(\"key\") DO UPDATE SET value = excluded.value, "
                        + "description = COALESCE(excluded.description, description), "
                        + "updated_at = excluded.updated_at",
                key, value, description, DateUtil.nowText());
    }

    @Override
    public List<AppConfig> findAll() {
        return queryList("SELECT \"key\", value, description, updated_at FROM app_config "
                + "ORDER BY \"key\"", resultSet -> {
            AppConfig config = new AppConfig();
            config.setKey(resultSet.getString("key"));
            config.setValue(resultSet.getString("value"));
            config.setDescription(resultSet.getString("description"));
            config.setUpdatedAt(DateUtil.parse(resultSet.getString("updated_at")));
            return config;
        });
    }
}
