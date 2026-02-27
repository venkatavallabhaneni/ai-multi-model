package com.venkat.multimodel.repository;

import com.venkat.multimodel.domain.PromptVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromptVersionRepository extends JpaRepository<PromptVersionEntity, Long> {
}
