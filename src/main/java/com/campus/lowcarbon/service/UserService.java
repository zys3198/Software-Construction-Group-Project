package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Review;
import com.campus.lowcarbon.model.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {

    Optional<User> findById(long id);

    List<Review> listReviews(long userId);
}
