package com.lattecosmos.brb.web;

import com.lattecosmos.brb.config.Secrets;
import com.lattecosmos.brb.service.PokeService;
import com.lattecosmos.brb.service.StatusService;
import com.lattecosmos.brb.web.dto.Dtos.ActivityOption;
import com.lattecosmos.brb.web.dto.Dtos.ExtendRequest;
import com.lattecosmos.brb.web.dto.Dtos.ManualView;
import com.lattecosmos.brb.web.dto.Dtos.Marked;
import com.lattecosmos.brb.web.dto.Dtos.OwnerStatus;
import com.lattecosmos.brb.web.dto.Dtos.PokeView;
import com.lattecosmos.brb.web.dto.Dtos.SetStatusRequest;
import com.lattecosmos.brb.web.dto.Dtos.ViewerKey;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * My side of the API. Every endpoint needs "Authorization: Bearer &lt;OWNER_TOKEN&gt;"
 * (checked by OwnerAuthInterceptor). iPhone Shortcuts call these too.
 */
@RestController
@RequestMapping("/api/owner")
public class OwnerController {

    private final StatusService statusService;
    private final PokeService pokeService;
    private final Secrets secrets;

    public OwnerController(StatusService statusService, PokeService pokeService, Secrets secrets) {
        this.statusService = statusService;
        this.pokeService = pokeService;
        this.secrets = secrets;
    }

    @GetMapping("/status")
    public OwnerStatus status() {
        return new OwnerStatus(
                statusService.activeManual().map(ManualView::of).orElse(null),
                statusService.isDriving(),
                statusService.viewerStatus(),
                pokeService.unreadCount());
    }

    @PostMapping("/status")
    public OwnerStatus set(@Valid @RequestBody SetStatusRequest req) {
        statusService.setManual(req.activity(), req.minutes(), req.privacy(), req.note());
        return status();
    }

    @PostMapping("/status/extend")
    public OwnerStatus extend(@Valid @RequestBody ExtendRequest req) {
        statusService.extend(req.minutes());
        return status();
    }

    @PostMapping("/status/end")
    public OwnerStatus end() {
        statusService.endManual();
        return status();
    }

    @PostMapping("/driving/start")
    public OwnerStatus startDriving() {
        statusService.startDriving();
        return status();
    }

    @PostMapping("/driving/stop")
    public OwnerStatus stopDriving() {
        statusService.stopDriving();
        return status();
    }

    @GetMapping("/activities")
    public List<ActivityOption> activities() {
        return ActivityOption.all();
    }

    /** Lets my control page build the link I share with him. */
    @GetMapping("/viewer-key")
    public ViewerKey viewerKey() {
        return new ViewerKey(secrets.viewerKey());
    }

    @GetMapping("/pokes")
    public List<PokeView> pokes() {
        return pokeService.unread().stream().map(PokeView::of).toList();
    }

    @PostMapping("/pokes/read")
    public Marked markPokesRead() {
        return new Marked(pokeService.markAllRead());
    }
}
