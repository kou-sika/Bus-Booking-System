package com.busbooking.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Live seat availability over Server-Sent Events. Clients get a "seats" ping and refetch the seat map.
 * Subscribers are held in memory: running several API instances needs a shared broker (e.g. Redis pub/sub).
 */
@Service
public class SeatStreamService {
    private final Map<Long, List<SseEmitter>> subscribers = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long tripId) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        subscribers.compute(tripId, (id, list) -> {
            if (list == null) list = new CopyOnWriteArrayList<>();
            list.add(emitter);
            return list;
        });
        Runnable remove = () -> remove(tripId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        send(tripId, emitter, "seats");
        return emitter;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSeatsChanged(Events.SeatsChanged event) {
        subscribers.getOrDefault(event.tripId(), List.of()).forEach(e -> send(event.tripId(), e, "seats"));
    }

    /** Keeps proxies from closing idle connections and drops dead ones. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        subscribers.forEach((tripId, list) -> list.forEach(e -> send(tripId, e, "ping")));
    }

    private void send(Long tripId, SseEmitter emitter, String name) {
        try {
            emitter.send(SseEmitter.event().name(name).data(tripId));
        } catch (IOException | IllegalStateException e) {
            remove(tripId, emitter);
        }
    }

    private void remove(Long tripId, SseEmitter emitter) {
        subscribers.computeIfPresent(tripId, (id, list) -> {
            list.remove(emitter);
            return list.isEmpty() ? null : list;
        });
    }
}
