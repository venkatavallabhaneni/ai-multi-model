package com.venkat.multimodel.repository;

import com.venkat.multimodel.domain.ModelVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelVersionRepository extends JpaRepository<ModelVersionEntity, Long> {
}
