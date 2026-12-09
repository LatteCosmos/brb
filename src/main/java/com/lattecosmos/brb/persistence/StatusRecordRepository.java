package com.lattecosmos.brb.persistence;

import com.lattecosmos.brb.domain.StatusType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StatusRecordRepository extends JpaRepository<StatusRecord, Long> {

    /** The most recent session of a given type (newest start time, then newest id). */
    Optional<StatusRecord> findFirstByTypeOrderByStartAtDescIdDesc(StatusType type);
}
