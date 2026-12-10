package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.OperationLog;

import java.time.LocalDate;
import java.util.List;

public interface OperationLogDao {

    void insert(OperationLog log);

    List<OperationLog> search(String keyword, String username, LocalDate from, LocalDate to, int limit);
}
