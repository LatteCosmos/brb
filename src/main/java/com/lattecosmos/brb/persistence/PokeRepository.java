package com.lattecosmos.brb.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface PokeRepository extends JpaRepository<Poke, Long> {

    List<Poke> findByReadAtIsNullOrderByCreatedAtAsc();

    long countByReadAtIsNull();

    long countByCreatedAtAfter(Instant since);

    @Modifying
    @Query("update Poke p set p.readAt = :now where p.readAt is null")
    int markAllRead(@Param("now") Instant now);
}
