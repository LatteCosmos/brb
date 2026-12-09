package com.lattecosmos.brb.service;

import com.lattecosmos.brb.config.AppProperties;
import com.lattecosmos.brb.domain.Activity;
import com.lattecosmos.brb.domain.Privacy;
import com.lattecosmos.brb.domain.Session;
import com.lattecosmos.brb.domain.StatusResolver;
import com.lattecosmos.brb.domain.StatusType;
import com.lattecosmos.brb.domain.ViewerStatus;
import com.lattecosmos.brb.persistence.StatusRecord;
import com.lattecosmos.brb.persistence.StatusRecordRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class StatusService {

    private final StatusRecordRepository repository;
    private final StatusResolver resolver;
    private final Clock clock;
    private final ApplicationEventPublisher events;
    private final Duration resumeWindow;

    public StatusService(StatusRecordRepository repository, StatusResolver resolver,
                         Clock clock, ApplicationEventPublisher events, AppProperties props) {
        this.repository = repository;
        this.resolver = resolver;
        this.clock = clock;
        this.events = events;
        this.resumeWindow = Duration.ofMinutes(props.justFinishedMinutes());
    }

    // ---------- reads ----------

    /** What his page shows right now (already privacy-filtered). */
    @Transactional(readOnly = true)
    public ViewerStatus viewerStatus() {
        return resolver.resolve(
                latest(StatusType.DRIVING).map(StatusRecord::toSession).orElse(null),
                latest(StatusType.MANUAL).map(StatusRecord::toSession).orElse(null),
                now());
    }

    /** My current manual session, if it hasn't ended. */
    @Transactional(readOnly = true)
    public Optional<Session> activeManual() {
        Instant now = now();
        return latest(StatusType.MANUAL)
                .filter(r -> r.isActiveAt(now))
                .map(StatusRecord::toSession);
    }

    @Transactional(readOnly = true)
    public boolean isDriving() {
        Instant now = now();
        return latest(StatusType.DRIVING).filter(r -> r.isActiveAt(now)).isPresent();
    }

    // ---------- my manual status ----------

    /** Start a new manual status; it replaces whatever manual status was running. */
    @Transactional
    public void setManual(Activity activity, int minutes, Privacy privacy, String note) {
        Instant now = now();
        endActiveManual(now);
        repository.save(StatusRecord.manual(
                activity, trimToNull(note), privacy == null ? Privacy.DETAILED : privacy,
                now, now.plus(Duration.ofMinutes(minutes))));
        changed();
    }

    /**
     * Add minutes ("续 25 分钟").
     * Works on a running status, and also on one that ended only a few minutes ago —
     * so the "time's up" banner can still offer "keep going".
     */
    @Transactional
    public void extend(int minutes) {
        Instant now = now();
        Duration extra = Duration.ofMinutes(minutes);
        StatusRecord last = latest(StatusType.MANUAL).orElseThrow(NoActiveStatusException::new);
        if (last.isActiveAt(now)) {
            last.setEndAt(last.getEndAt().plus(extra));
        } else if (!last.getEndAt().plus(resumeWindow).isBefore(now)) {
            last.setEndAt(now.plus(extra));
        } else {
            throw new NoActiveStatusException();
        }
        changed();
    }

    /** Finish the manual status early. Safe to call when nothing is running. */
    @Transactional
    public void endManual() {
        if (endActiveManual(now())) {
            changed();
        }
    }

    // ---------- driving (called by the iPhone automation) ----------

    @Transactional
    public void startDriving() {
        Instant now = now();
        boolean alreadyDriving = latest(StatusType.DRIVING).filter(r -> r.isActiveAt(now)).isPresent();
        if (!alreadyDriving) {
            repository.save(StatusRecord.drivingFrom(now));
            changed();
        }
    }

    @Transactional
    public void stopDriving() {
        Instant now = now();
        latest(StatusType.DRIVING).filter(r -> r.isActiveAt(now)).ifPresent(r -> {
            r.setEndAt(now);
            changed();
        });
    }

    // ---------- helpers ----------

    private boolean endActiveManual(Instant now) {
        Optional<StatusRecord> active = latest(StatusType.MANUAL).filter(r -> r.isActiveAt(now));
        active.ifPresent(r -> r.setEndAt(now));
        return active.isPresent();
    }

    private Optional<StatusRecord> latest(StatusType type) {
        return repository.findFirstByTypeOrderByStartAtDescIdDesc(type);
    }

    /** Tells LiveUpdates to push the new status once this transaction commits. */
    private void changed() {
        events.publishEvent(new StatusChangedEvent());
    }

    private Instant now() {
        return clock.instant();
    }

    private static String trimToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.strip();
    }
}
