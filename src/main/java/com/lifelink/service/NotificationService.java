package com.lifelink.service;

import com.lifelink.model.BloodRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final String REQUESTS_TOPIC = "/topic/requests";

    private final SimpMessagingTemplate messagingTemplate;

    public void notifyNewRequest(BloodRequest request) {
        messagingTemplate.convertAndSend(REQUESTS_TOPIC, request);
    }
}
