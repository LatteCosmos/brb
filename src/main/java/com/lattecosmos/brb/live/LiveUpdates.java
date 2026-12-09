package com.lattecosmos.brb.live;

import com.lattecosmos.brb.domain.ViewerStatus;
import com.lattecosmos.brb.service.StatusChangedEvent;
import com.lattecosmos.brb.service.StatusService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Pushes my status to every open copy of his page using Server-Sent Events (SSE).
 *
 * Two triggers:
 *  1. Right after I change something (event fired after the DB transaction commits).
 *  2. A 5-second tick, which catches changes caused only by time passing,
 *     e.g. a 45-minute session running out.
 */
@Component
public class LiveUpdates {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final AtomicReference<ViewerStatus> lastSent = new AtomicReference<>();
    private final StatusService statusService;

    public LiveUpdates(StatusService statusService) {
        this.statusService = statusService;
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L); // no server timeout; heartbeats keep proxies happy
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        send(emitter, statusService.viewerStatus());
        return emitter;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(StatusChangedEvent event) {
        pushIfChanged(true);
    }

    @Scheduled(fixedDelay = 5_000)
    public void tick() {
        pushIfChanged(false);
    }

    /** SSE comment lines keep idle connections from being closed by proxies / mobile networks. */
    @Scheduled(fixedRate = 20_000)
    public void heartbeat() {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().comment("ping"));
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }

    public int connectedViewers() {
        return emitters.size();
    }

    private void pushIfChanged(boolean force) {
        ViewerStatus current = statusService.viewerStatus();
        ViewerStatus previous = lastSent.getAndSet(current);
        if (force || !current.equals(previous)) {
            for (SseEmitter emitter : emitters) {
                send(emitter, current);
            }
        }
    }

    private void send(SseEmitter emitter, ViewerStatus status) {
        try {
            emitter.send(SseEmitter.event().name("status").data(status));
        } catch (IOException | IllegalStateException e) {
            emitters.remove(emitter);
        }
    }
}
