package com.djam.leadsapi.lead;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Tenant-isolated Server-Sent Events hub. Events carry identifiers and statuses only (zero PII).
 */
@Component
public class LeadStreamHub {

    private static final Logger log = LoggerFactory.getLogger(LeadStreamHub.class);
    private static final long EMITTER_TIMEOUT_MS = 30L * 60L * 1000L;

    private final Map<UUID, List<SseEmitter>> emittersByTenant = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID tenantId) {
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        List<SseEmitter> tenantEmitters = emittersByTenant.computeIfAbsent(tenantId, k -> new CopyOnWriteArrayList<>());
        tenantEmitters.add(emitter);
        Runnable cleanup = () -> tenantEmitters.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());
        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("tenantId", tenantId.toString()), MediaType.APPLICATION_JSON));
        } catch (IOException ex) {
            cleanup.run();
        }
        return emitter;
    }

    public int subscriberCount(UUID tenantId) {
        return emittersByTenant.getOrDefault(tenantId, List.of()).size();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onLeadChanged(LeadChangedEvent event) {
        List<SseEmitter> tenantEmitters = emittersByTenant.get(event.tenantId());
        if (tenantEmitters == null || tenantEmitters.isEmpty()) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("leadId", event.leadId().toString());
        data.put("countryCode", event.countryCode());
        data.put("status", event.status().name());
        data.put("version", event.version());
        for (SseEmitter emitter : tenantEmitters) {
            try {
                emitter.send(SseEmitter.event().name(event.type()).data(data, MediaType.APPLICATION_JSON));
            } catch (IOException | IllegalStateException ex) {
                tenantEmitters.remove(emitter);
                log.debug("sse_emitter_dropped tenantId={}", event.tenantId());
            }
        }
    }
}
