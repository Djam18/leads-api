package com.djam.leadsapi.notification;

import com.djam.leadsapi.common.util.PiiMasker;
import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class LoggingNotificationGateway implements NotificationGateway {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationGateway.class);
    private final ObjectMapper objectMapper;

    public LoggingNotificationGateway(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void dispatchConfirmation(UUID outboxId, UUID leadId, OutboxChannel channel, String payloadJson) {
        JsonNode node = objectMapper.readTree(payloadJson);
        String maskedPhone = PiiMasker.maskPhoneE164(node.path("phoneE164").asString(""));
        String countryCode = node.path("countryCode").asString("??");
        log.info("notification_dispatched outboxId={} leadId={} channel={} market={} recipient={}",
                outboxId, leadId, channel, countryCode, maskedPhone);
    }
}
