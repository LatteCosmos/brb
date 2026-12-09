package com.lattecosmos.brb.dates;

import com.lattecosmos.brb.config.AppProperties;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class DatePlanService {

    /** What both pages show for one plan. */
    public record DatePlanView(
            Long id,
            String title,
            String location,
            String note,
            Instant startAt,
            Instant endAt,
            Person createdBy,
            String createdByName,
            String googleCalendarUrl
    ) {
    }

    private final DatePlanRepository repository;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final AppProperties props;

    public DatePlanService(DatePlanRepository repository, ApplicationEventPublisher events,
                           Clock clock, AppProperties props) {
        this.repository = repository;
        this.events = events;
        this.clock = clock;
        this.props = props;
    }

    @Transactional
    public DatePlanView create(String title, Instant startAt, int durationMinutes,
                               String location, String note, Person by) {
        Instant now = clock.instant();
        DatePlan plan = repository.save(new DatePlan(
                title.strip(), trimToNull(location), trimToNull(note),
                startAt, startAt.plus(Duration.ofMinutes(durationMinutes)),
                by, now, ReminderPolicy.initial(startAt, now)));
        events.publishEvent(new DateEvents.Created(plan.toEvent(), by));
        return view(plan);
    }

    @Transactional(readOnly = true)
    public List<DatePlanView> upcoming() {
        return repository.findByEndAtAfterOrderByStartAtAsc(clock.instant()).stream().map(this::view).toList();
    }

    @Transactional
    public void cancel(long id, Person by) {
        DatePlan plan = repository.findById(id).orElseThrow(DateNotFoundException::new);
        repository.delete(plan);
        events.publishEvent(new DateEvents.Cancelled(plan.toEvent(), by));
    }

    @Transactional(readOnly = true)
    public CalendarEvent event(long id) {
        return repository.findById(id).map(DatePlan::toEvent).orElseThrow(DateNotFoundException::new);
    }

    /** Plans from the last 30 days onwards, for the subscribable calendar. */
    @Transactional(readOnly = true)
    public List<CalendarEvent> feed() {
        return repository.findByStartAtAfterOrderByStartAtAsc(clock.instant().minus(Duration.ofDays(30)))
                .stream().map(DatePlan::toEvent).toList();
    }

    public String nameOf(Person person) {
        return person == Person.ME ? props.displayName() : props.partnerName();
    }

    private DatePlanView view(DatePlan p) {
        return new DatePlanView(p.getId(), p.getTitle(), p.getLocation(), p.getNote(),
                p.getStartAt(), p.getEndAt(), p.getCreatedBy(), nameOf(p.getCreatedBy()),
                CalendarLinks.google(p.toEvent()));
    }

    private static String trimToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.strip();
    }
}
