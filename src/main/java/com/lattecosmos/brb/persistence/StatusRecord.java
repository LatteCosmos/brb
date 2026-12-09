package com.lattecosmos.brb.persistence;

import com.lattecosmos.brb.domain.Activity;
import com.lattecosmos.brb.domain.Privacy;
import com.lattecosmos.brb.domain.Session;
import com.lattecosmos.brb.domain.StatusType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "status_record")
public class StatusRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_type", nullable = false, length = 16)
    private StatusType type;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Activity activity;

    @Column(length = 60)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Privacy privacy;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at")
    private Instant endAt;

    protected StatusRecord() {
        // for JPA
    }

    private StatusRecord(StatusType type, Activity activity, String note, Privacy privacy,
                         Instant startAt, Instant endAt) {
        this.type = type;
        this.activity = activity;
        this.note = note;
        this.privacy = privacy;
        this.startAt = startAt;
        this.endAt = endAt;
    }

    public static StatusRecord manual(Activity activity, String note, Privacy privacy,
                                      Instant startAt, Instant endAt) {
        return new StatusRecord(StatusType.MANUAL, activity, note, privacy, startAt, endAt);
    }

    public static StatusRecord drivingFrom(Instant startAt) {
        return new StatusRecord(StatusType.DRIVING, null, null, null, startAt, null);
    }

    public Session toSession() {
        return new Session(type, activity, note, privacy, startAt, endAt);
    }

    public boolean isActiveAt(Instant now) {
        return endAt == null || endAt.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public StatusType getType() {
        return type;
    }

    public Activity getActivity() {
        return activity;
    }

    public String getNote() {
        return note;
    }

    public Privacy getPrivacy() {
        return privacy;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public void setEndAt(Instant endAt) {
        this.endAt = endAt;
    }
}
