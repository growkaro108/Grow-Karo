package com.growkaro.backend.common;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.growkaro.backend.service.AdminAPIService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class BackendHealthBroadcaster {

    private static final long EMITTER_TIMEOUT = 0L;

    private final AdminAPIService adminAPIService;
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public BackendHealthBroadcaster(AdminAPIService adminAPIService) {
        this.adminAPIService = adminAPIService;
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError((error) -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
            sendHealth(emitter);
        } catch (IOException | RuntimeException error) {
            emitters.remove(emitter);
            emitter.completeWithError(error);
            log.warn("Could not initialize backend health event stream", error);
        }

        return emitter;
    }

    @Scheduled(fixedRate = 10_000)
    public void publishHealth() {
        if (emitters.isEmpty()) {
            return;
        }

        List<Map<String, Object>> health;
        try {
            health = adminAPIService.getSystemHealth();
        } catch (RuntimeException error) {
            log.error("Failed to collect backend health metrics", error);
            broadcastError();
            return;
        }

        List<SseEmitter> disconnected = new java.util.ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("health").data(health));
            } catch (IOException | RuntimeException error) {
                disconnected.add(emitter);
            }
        }
        emitters.removeAll(disconnected);
    }

    private void sendHealth(SseEmitter emitter) throws IOException {
        emitter.send(SseEmitter.event().name("health").data(adminAPIService.getSystemHealth()));
    }

    private void broadcastError() {
        List<SseEmitter> disconnected = new java.util.ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("health-error").data("Health metrics unavailable"));
            } catch (IOException | RuntimeException error) {
                disconnected.add(emitter);
            }
        }
        emitters.removeAll(disconnected);
    }
}
