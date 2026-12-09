package com.lattecosmos.brb.dates;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "date_plan")
public class DatePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String uid;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(length = 120)
    private String location;

    @Column(length = 300)
    private String note;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "created_by", nullable = false, length = 8)
    private Person createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reminded_day_before", nullable = false)
    private boolean remindedDayBefore;

    @Column(name = "reminded_soon", nullable = false)
    private boolean remindedSoon;

    protected DatePlan() {
        // for JPA
    }

    public DatePlan(String title, String location, String note, Instant startAt, Instant endAt,
                    Person createdBy, Instant createdAt, ReminderPolicy.Flags flags) {
        this.uid = UUID.randomUUID().toString();
        this.title = title;
        this.location = location;
        this.note = note;
        this.startAt = startAt;
        this.endAt = endAt;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
        applyFlags(flags);
    }

    public CalendarEvent toEvent() {
        return new CalendarEvent(uid, title, location, note, startAt, endAt);
    }

    public ReminderPolicy.Flags flags() {
        return new ReminderPolicy.Flags(remindedDayBefore, remindedSoon);
    }

    public void applyFlags(ReminderPolicy.Flags flags) {
        this.remindedDayBefore = flags.dayBeforeDone();
        this.remindedSoon = flags.soonDone();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public String getNote() {
        return note;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public Person getCreatedBy() {
        return createdBy;
    }
}
