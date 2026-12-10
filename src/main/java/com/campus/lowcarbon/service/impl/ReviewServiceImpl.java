package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.db.TransactionTemplate;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.pattern.CreditStrategy;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.util.Validator;

import java.util.List;

public class ReviewServiceImpl extends AbstractService implements ReviewService {

    private final FlowRecordDao flowRecordDao;
    private final ReviewDao reviewDao;
    private final UserDao userDao;
    private final CreditStrategy creditStrategy;
    private final TransactionTemplate transactionTemplate;

    public ReviewServiceImpl(FlowRecordDao flowRecordDao, ReviewDao reviewDao, UserDao userDao,
                             CreditStrategy creditStrategy, TransactionTemplate transactionTemplate,
                             OperationLogDao operationLogDao) {
        super(operationLogDao);
        this.flowRecordDao = flowRecordDao;
        this.reviewDao = reviewDao;
        this.userDao = userDao;
        this.creditStrategy = creditStrategy;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void submit(long flowId, long reviewerId, int rating, String comment) {
        try {
            Validator.validateRating(rating);
            Validator.validateComment(comment);
            FlowRecord flow = flowRecordDao.findById(flowId)
                    .orElseThrow(() -> new BusinessException("流转记录不存在"));
            if (flow.getStatus() != FlowStatus.COMPLETED) {
                throw new BusinessException("只有已完成的流转才能评价");
            }
            if (flow.getBuyerId() != reviewerId && flow.getSellerId() != reviewerId) {
                throw new BusinessException("只有流转双方可以评价");
            }
            if (reviewDao.existsByFlowAndReviewer(flowId, reviewerId)) {
                throw new BusinessException("你已评价过本次流转");
            }
            long revieweeId = flow.getBuyerId() == reviewerId ? flow.getSellerId() : flow.getBuyerId();
            if (revieweeId == reviewerId) {
                throw new BusinessException("不能评价自己");
            }
            int window = ConfigManager.getInstance().getInt("credit.recent.window", 10);
            transactionTemplate.execute(() -> {
                Review review = new Review();
                review.setFlowId(flowId);
                review.setReviewerId(reviewerId);
                review.setRevieweeId(revieweeId);
                review.setRating(rating);
                review.setComment(comment == null || comment.isBlank() ? null : comment.trim());
                reviewDao.insert(review);

                double average = reviewDao.averageRecentRating(revieweeId, window);
                User reviewee = userDao.findById(revieweeId)
                        .orElseThrow(() -> new BusinessException("被评价用户不存在"));
                int newCredit = creditStrategy.adjust(reviewee.getCreditScore(), average);
                userDao.updateCredit(revieweeId, newCredit);
                audit(reviewerId, "REVIEW_SUBMIT", "FLOW", flowId,
                        "评价用户 " + reviewee.getUsername() + "，评分 " + rating
                                + "，信用分 " + reviewee.getCreditScore() + " -> " + newCredit, true);
            });
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.REVIEW);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.USER);
        } catch (AppException e) {
            audit(reviewerId, "REVIEW_SUBMIT", "FLOW", flowId, "评价失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public List<Review> listByReviewee(long userId) {
        return reviewDao.listByReviewee(userId);
    }

    @Override
    public boolean hasReviewed(long flowId, long reviewerId) {
        return reviewDao.existsByFlowAndReviewer(flowId, reviewerId);
    }
}
