package com.lattecosmos.brb.dates;

import com.lattecosmos.brb.dates.ContactService.Contacts;
import com.lattecosmos.brb.dates.DatePlanService.DatePlanView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Date plans, served on both sides:
 *   /api/owner/...  (my control page, bearer token)  → actions count as ME
 *   /api/view/...   (his page, ?k= link key)         → actions count as HIM
 * The existing interceptors protect both prefixes.
 */
@RestController
@RequestMapping("/api/{side:owner|view}")
public class DatesController {

    public record CreateDateRequest(
            @NotBlank(message = "Give the date a name") @Size(max = 80, message = "Name must be 80 characters or fewer") String title,
            @NotNull(message = "Pick a date and time") @Future(message = "Pick a time in the future") Instant startAt,
            @NotNull(message = "Pick how long") @Min(value = 15, message = "At least 15 minutes")
            @Max(value = 1440, message = "At most 24 hours") Integer durationMinutes,
            @Size(max = 120, message = "Place must be 120 characters or fewer") String location,
            @Size(max = 300, message = "Note must be 300 characters or fewer") String note
    ) {
    }

    public record ContactsRequest(
            @Email(message = "That email doesn't look right") @Size(max = 254) String me,
            @Email(message = "That email doesn't look right") @Size(max = 254) String him
    ) {
    }

    private static final MediaType CALENDAR = new MediaType("text", "calendar", StandardCharsets.UTF_8);

    private final DatePlanService dates;
    private final ContactService contacts;
    private final Clock clock;

    public DatesController(DatePlanService dates, ContactService contacts, Clock clock) {
        this.dates = dates;
        this.contacts = contacts;
        this.clock = clock;
    }

    @GetMapping("/dates")
    public List<DatePlanView> list() {
        return dates.upcoming();
    }

    @PostMapping("/dates")
    public DatePlanView create(@PathVariable("side") String side, @Valid @RequestBody CreateDateRequest req) {
        return dates.create(req.title(), req.startAt(), req.durationMinutes(), req.location(), req.note(), who(side));
    }

    @DeleteMapping("/dates/{id}")
    public ResponseEntity<Void> cancel(@PathVariable("side") String side, @PathVariable("id") long id) {
        dates.cancel(id, who(side));
        return ResponseEntity.noContent().build();
    }

    /** One plan as a .ics file — tapping it on an iPhone offers "Add to Calendar". */
    @GetMapping("/dates/{id}/ics")
    public ResponseEntity<byte[]> ics(@PathVariable("id") long id) {
        String body = IcsWriter.single(dates.event(id), clock.instant());
        return calendar(body, "date-" + id + ".ics");
    }

    /** Subscribable calendar with every plan; calendar apps re-download it about once an hour. */
    @GetMapping("/calendar.ics")
    public ResponseEntity<byte[]> feed() {
        String body = IcsWriter.feed(dates.feed(), clock.instant(), "Our dates 💕");
        return calendar(body, "our-dates.ics");
    }

    @GetMapping("/contacts")
    public Contacts getContacts() {
        return contacts.get();
    }

    @PutMapping("/contacts")
    public Contacts saveContacts(@Valid @RequestBody ContactsRequest req) {
        return contacts.save(req.me(), req.him());
    }

    private static Person who(String side) {
        return "owner".equals(side) ? Person.ME : Person.HIM;
    }

    private static ResponseEntity<byte[]> calendar(String body, String filename) {
        return ResponseEntity.ok()
                .contentType(CALENDAR)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(body.getBytes(StandardCharsets.UTF_8));
    }
}
