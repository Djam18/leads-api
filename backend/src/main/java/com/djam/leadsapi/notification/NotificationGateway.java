package com.djam.leadsapi.notification;

import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import java.util.UUID;

public interface NotificationGateway {

    void dispatchConfirmation(UUID outboxId, UUID leadId, OutboxChannel channel, String payloadJson);
}
