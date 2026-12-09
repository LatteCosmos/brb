package com.lattecosmos.brb.dates;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface DatePlanRepository extends JpaRepository<DatePlan, Long> {

    /** Plans that haven't finished yet, soonest first. */
    List<DatePlan> findByEndAtAfterOrderByStartAtAsc(Instant now);

    /** For the calendar feed: recent and future plans. */
    List<DatePlan> findByStartAtAfterOrderByStartAtAsc(Instant since);

    /** Candidates for the reminder job. */
    List<DatePlan> findByStartAtBetweenAndRemindedSoonFalse(Instant from, Instant to);
}
