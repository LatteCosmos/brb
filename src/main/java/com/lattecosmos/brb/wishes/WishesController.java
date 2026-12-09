package com.lattecosmos.brb.wishes;

import com.lattecosmos.brb.dates.Person;
import com.lattecosmos.brb.wishes.WishService.WishView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The "someday" list, on both sides like date plans:
 *   /api/owner/wishes → actions count as ME,  /api/view/wishes → actions count as HIM.
 */
@RestController
@RequestMapping("/api/{side:owner|view}/wishes")
public class WishesController {

    public record AddWishRequest(
            @NotBlank(message = "Write a place or idea") @Size(max = 60, message = "Keep it under 60 characters") String title,
            @Size(max = 16) String emoji
    ) {
    }

    private final WishService wishes;

    public WishesController(WishService wishes) {
        this.wishes = wishes;
    }

    @GetMapping
    public List<WishView> list() {
        return wishes.list();
    }

    @PostMapping
    public WishView add(@PathVariable("side") String side, @Valid @RequestBody AddWishRequest req) {
        return wishes.add(req.title(), req.emoji(), who(side));
    }

    @PostMapping("/{id}/like")
    public WishView like(@PathVariable("side") String side, @PathVariable("id") long id) {
        return wishes.toggleLike(id, who(side));
    }

    @PostMapping("/{id}/done")
    public WishView done(@PathVariable("id") long id) {
        return wishes.toggleDone(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        wishes.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static Person who(String side) {
        return "owner".equals(side) ? Person.ME : Person.HIM;
    }
}
