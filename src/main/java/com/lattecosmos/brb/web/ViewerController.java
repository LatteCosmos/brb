package com.lattecosmos.brb.web;

import com.lattecosmos.brb.config.AppProperties;
import com.lattecosmos.brb.domain.Scene;
import com.lattecosmos.brb.domain.ViewerStatus;
import com.lattecosmos.brb.live.LiveUpdates;
import com.lattecosmos.brb.service.PokeService;
import com.lattecosmos.brb.service.StatusService;
import com.lattecosmos.brb.web.dto.Dtos.PokeRequest;
import com.lattecosmos.brb.web.dto.Dtos.PokeResult;
import com.lattecosmos.brb.web.dto.Dtos.Profile;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** His side of the API: read-only status + pokes. Needs ?k=&lt;VIEWER_KEY&gt;. */
@RestController
@RequestMapping("/api/view")
public class ViewerController {

    private final StatusService statusService;
    private final PokeService pokeService;
    private final LiveUpdates liveUpdates;
    private final AppProperties props;

    public ViewerController(StatusService statusService, PokeService pokeService,
                            LiveUpdates liveUpdates, AppProperties props) {
        this.statusService = statusService;
        this.pokeService = pokeService;
        this.liveUpdates = liveUpdates;
        this.props = props;
    }

    @GetMapping("/profile")
    public Profile profile() {
        return new Profile(props.displayName());
    }

    @GetMapping("/status")
    public ViewerStatus status() {
        return statusService.viewerStatus();
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return liveUpdates.subscribe();
    }

    @PostMapping("/poke")
    public PokeResult poke(@Valid @RequestBody(required = false) PokeRequest req) {
        pokeService.poke(req == null ? null : req.message());
        Scene scene = statusService.viewerStatus().scene();
        boolean busy = scene != Scene.IDLE && scene != Scene.JUST_DONE;
        return new PokeResult(true, busy);
    }
}
