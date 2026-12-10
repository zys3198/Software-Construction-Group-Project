package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.ReviewDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.service.UserService;

import java.util.List;
import java.util.Optional;

public class UserServiceImpl implements UserService {

    private final UserDao userDao;
    private final ReviewDao reviewDao;

    public UserServiceImpl(UserDao userDao, ReviewDao reviewDao) {
        this.userDao = userDao;
        this.reviewDao = reviewDao;
    }

    @Override
    public Optional<User> findById(long id) {
        return userDao.findById(id);
    }

    @Override
    public List<Review> listReviews(long userId) {
        return reviewDao.listByReviewee(userId);
    }
}
