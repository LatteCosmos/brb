package com.lattecosmos.brb.wishes;

import com.lattecosmos.brb.config.AppProperties;
import com.lattecosmos.brb.dates.Person;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class WishService {

    /** What both pages show for one item. */
    public record WishView(
            Long id,
            String title,
            String emoji,
            Person addedBy,
            String addedByName,
            boolean likedByMe,
            boolean likedByHim,
            boolean bothWant,
            boolean done,
            Instant doneAt,
            Instant createdAt
    ) {
    }

    /** Open items first (newest first), then done ones (most recently done first). */
    private static final Comparator<WishItem> ORDER = Comparator
            .comparing(WishItem::isDone)
            .thenComparing((WishItem w) -> w.isDone() ? w.getDoneAt() : w.getCreatedAt(), Comparator.reverseOrder());

    private final WishItemRepository repository;
    private final Clock clock;
    private final AppProperties props;

    public WishService(WishItemRepository repository, Clock clock, AppProperties props) {
        this.repository = repository;
        this.clock = clock;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public List<WishView> list() {
        return repository.findAllByOrderByCreatedAtDesc().stream().sorted(ORDER).map(this::view).toList();
    }

    @Transactional
    public WishView add(String title, String emoji, Person by) {
        String cleanEmoji = (emoji == null || emoji.isBlank()) ? null : emoji.strip();
        return view(repository.save(new WishItem(title.strip(), cleanEmoji, by, clock.instant())));
    }

    /** ❤️ "me too" — tapping again removes the heart. */
    @Transactional
    public WishView toggleLike(long id, Person by) {
        WishItem item = find(id);
        item.setLiked(by, !item.isLikedBy(by));
        return view(item);
    }

    /** "We did it!" — tapping again moves it back to the open list. */
    @Transactional
    public WishView toggleDone(long id) {
        WishItem item = find(id);
        item.setDoneAt(item.isDone() ? null : clock.instant());
        return view(item);
    }

    @Transactional
    public void delete(long id) {
        repository.delete(find(id));
    }

    private WishItem find(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "That item doesn't exist anymore"));
    }

    private WishView view(WishItem w) {
        String name = w.getAddedBy() == Person.ME ? props.displayName() : props.partnerName();
        return new WishView(w.getId(), w.getTitle(), w.getEmoji(), w.getAddedBy(), name,
                w.isLikedByMe(), w.isLikedByHim(), w.isLikedByMe() && w.isLikedByHim(),
                w.isDone(), w.getDoneAt(), w.getCreatedAt());
    }
}
