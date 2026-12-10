package com.campus.lowcarbon.dao.impl;

import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.util.DateUtil;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class JdbcReviewDao extends BaseDao implements ReviewDao {

    private static final String BASE_SELECT = "SELECT r.id, r.flow_id, r.reviewer_id, "
            + "u.username AS reviewer_name, r.reviewee_id, r.rating, r.comment, r.created_at "
            + "FROM review r JOIN user u ON u.id = r.reviewer_id";

    private Review map(ResultSet resultSet) throws SQLException {
        Review review = new Review();
        review.setId(resultSet.getLong("id"));
        review.setFlowId(resultSet.getLong("flow_id"));
        review.setReviewerId(resultSet.getLong("reviewer_id"));
        review.setReviewerName(resultSet.getString("reviewer_name"));
        review.setRevieweeId(resultSet.getLong("reviewee_id"));
        review.setRating(resultSet.getInt("rating"));
        review.setComment(resultSet.getString("comment"));
        review.setCreatedAt(DateUtil.parse(resultSet.getString("created_at")));
        return review;
    }

    @Override
    public long insert(Review review) {
        return insert("INSERT INTO review (flow_id, reviewer_id, reviewee_id, rating, comment, "
                        + "created_at) VALUES (?, ?, ?, ?, ?, ?)",
                review.getFlowId(), review.getReviewerId(), review.getRevieweeId(),
                review.getRating(), review.getComment(), DateUtil.nowText());
    }

    @Override
    public boolean existsByFlowAndReviewer(long flowId, long reviewerId) {
        return queryLong("SELECT COUNT(*) FROM review WHERE flow_id = ? AND reviewer_id = ?",
                flowId, reviewerId) > 0;
    }

    @Override
    public List<Review> listByReviewee(long revieweeId) {
        return queryList(BASE_SELECT + " WHERE r.reviewee_id = ? "
                        + "ORDER BY r.created_at DESC, r.id DESC",
                this::map, revieweeId);
    }

    @Override
    public double averageRecentRating(long revieweeId, int limit) {
        return queryDouble("SELECT AVG(rating) FROM (SELECT rating FROM review "
                        + "WHERE reviewee_id = ? ORDER BY created_at DESC, id DESC LIMIT ?)",
                revieweeId, limit);
    }

    @Override
    public long countByReviewee(long revieweeId) {
        return queryLong("SELECT COUNT(*) FROM review WHERE reviewee_id = ?", revieweeId);
    }
}
