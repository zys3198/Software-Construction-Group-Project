package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.StatsRow;

import java.nio.file.Path;
import java.util.List;

public interface StatsService {

    List<StatsRow> personal(long userId);

    List<StatsRow> platform(long adminId);

    void exportCsv(List<StatsRow> rows, Path target);
}
