package com.lattecosmos.brb.wishes;

import com.lattecosmos.brb.dates.Person;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Something we'd like to do together "someday" — no date yet. */
@Entity
@Table(name = "wish_item")
public class WishItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String title;

    @Column(length = 16)
    private String emoji;

    @Enumerated(EnumType.STRING)
    @Column(name = "added_by", nullable = false, length = 8)
    private Person addedBy;

    @Column(name = "liked_by_me", nullable = false)
    private boolean likedByMe;

    @Column(name = "liked_by_him", nullable = false)
    private boolean likedByHim;

    @Column(name = "done_at")
    private Instant doneAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WishItem() {
        // for JPA
    }

    /** Whoever adds an item obviously wants to do it, so their heart starts filled. */
    public WishItem(String title, String emoji, Person addedBy, Instant createdAt) {
        this.title = title;
        this.emoji = emoji;
        this.addedBy = addedBy;
        this.createdAt = createdAt;
        setLiked(addedBy, true);
    }

    public boolean isLikedBy(Person person) {
        return person == Person.ME ? likedByMe : likedByHim;
    }

    public void setLiked(Person person, boolean liked) {
        if (person == Person.ME) {
            likedByMe = liked;
        } else {
            likedByHim = liked;
        }
    }

    public boolean isDone() {
        return doneAt != null;
    }

    public void setDoneAt(Instant doneAt) {
        this.doneAt = doneAt;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getEmoji() {
        return emoji;
    }

    public Person getAddedBy() {
        return addedBy;
    }

    public boolean isLikedByMe() {
        return likedByMe;
    }

    public boolean isLikedByHim() {
        return likedByHim;
    }

    public Instant getDoneAt() {
        return doneAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
