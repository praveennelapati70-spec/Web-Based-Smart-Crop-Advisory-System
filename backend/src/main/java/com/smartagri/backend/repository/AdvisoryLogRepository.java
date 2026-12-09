package com.smartagri.backend.repository;

import com.smartagri.backend.model.AdvisoryLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdvisoryLogRepository extends JpaRepository<AdvisoryLog, Long> {
}
