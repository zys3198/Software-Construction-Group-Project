package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.Review;

import java.util.List;

public interface ReviewDao {

    long insert(Review review);

    boolean existsByFlowAndReviewer(long flowId, long reviewerId);

    List<Review> listByReviewee(long revieweeId);

    double averageRecentRating(long revieweeId, int limit);

    long countByReviewee(long revieweeId);
}
