package com.venkat.multimodel.repository;

import com.venkat.multimodel.domain.RequestMetricEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequestMetricRepository extends JpaRepository<RequestMetricEntity, Long> {
}
