package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Review;

import java.util.List;

public interface ReviewService {

    void submit(long flowId, long reviewerId, int rating, String comment);

    List<Review> listByReviewee(long userId);

    boolean hasReviewed(long flowId, long reviewerId);
}
