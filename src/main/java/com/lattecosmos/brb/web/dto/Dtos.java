package com.lattecosmos.brb.web.dto;

import com.lattecosmos.brb.domain.Activity;
import com.lattecosmos.brb.domain.Privacy;
import com.lattecosmos.brb.domain.Session;
import com.lattecosmos.brb.domain.ViewerStatus;
import com.lattecosmos.brb.persistence.Poke;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Request / response shapes for the REST API, grouped in one file to keep the project small. */
public final class Dtos {

    private Dtos() {
    }

    // ---------- requests ----------

    public record SetStatusRequest(
            @NotNull(message = "activity is required") Activity activity,
            @NotNull(message = "minutes is required")
            @Min(value = 5, message = "minutes must be at least 5")
            @Max(value = 480, message = "minutes must be at most 480") Integer minutes,
            Privacy privacy,
            @Size(max = 60, message = "note must be 60 characters or fewer") String note
    ) {
    }

    public record ExtendRequest(
            @NotNull(message = "minutes is required")
            @Min(value = 1, message = "minutes must be at least 1")
            @Max(value = 240, message = "minutes must be at most 240") Integer minutes
    ) {
    }

    public record PokeRequest(
            @Size(max = 80, message = "message must be 80 characters or fewer") String message
    ) {
    }

    // ---------- responses ----------

    /** Everything my control page needs in one call. */
    public record OwnerStatus(
            ManualView manual,
            boolean driving,
            ViewerStatus whatHeSees,
            long unreadPokes
    ) {
    }

    public record ManualView(
            Activity activity,
            String activityLabel,
            String note,
            Privacy privacy,
            Instant startAt,
            Instant endAt
    ) {
        public static ManualView of(Session s) {
            return new ManualView(s.activity(), s.activity().zhLabel(), s.note(), s.privacy(), s.startAt(), s.endAt());
        }
    }

    public record ActivityOption(Activity id, String label, String emoji) {
        public static List<ActivityOption> all() {
            return Arrays.stream(Activity.values())
                    .map(a -> new ActivityOption(a, a.zhLabel(), a.emoji()))
                    .toList();
        }
    }

    public record PokeView(Long id, String message, Instant createdAt) {
        public static PokeView of(Poke p) {
            return new PokeView(p.getId(), p.getMessage(), p.getCreatedAt());
        }
    }

    public record PokeResult(boolean delivered, boolean sheIsBusy) {
    }

    public record Profile(String name) {
    }

    public record ViewerKey(String key) {
    }

    public record Marked(int marked) {
    }

    public record ApiError(String error) {
    }
}
