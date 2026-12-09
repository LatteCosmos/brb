package com.lattecosmos.brb.service;

import com.lattecosmos.brb.persistence.Poke;
import com.lattecosmos.brb.persistence.PokeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class PokeService {

    /** Simple guard so a stuck button (or a leaked link) can't flood the table. */
    static final int MAX_POKES_PER_WINDOW = 20;
    static final Duration WINDOW = Duration.ofMinutes(10);

    private final PokeRepository repository;
    private final Clock clock;

    public PokeService(PokeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void poke(String message) {
        Instant now = clock.instant();
        if (repository.countByCreatedAtAfter(now.minus(WINDOW)) >= MAX_POKES_PER_WINDOW) {
            throw new TooManyPokesException();
        }
        String clean = (message == null || message.isBlank()) ? null : message.strip();
        repository.save(new Poke(clean, now));
    }

    @Transactional(readOnly = true)
    public List<Poke> unread() {
        return repository.findByReadAtIsNullOrderByCreatedAtAsc();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByReadAtIsNull();
    }

    @Transactional
    public int markAllRead() {
        return repository.markAllRead(clock.instant());
    }
}
