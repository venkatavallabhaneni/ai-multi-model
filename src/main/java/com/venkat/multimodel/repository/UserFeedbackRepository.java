package com.venkat.multimodel.repository;

import com.venkat.multimodel.domain.UserFeedbackEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserFeedbackRepository extends JpaRepository<UserFeedbackEntity, Long> {
}
