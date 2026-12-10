package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Recommendation;

import java.util.List;

public interface RecommendService {

    List<Recommendation> recommend(long userId, int limit);
}
