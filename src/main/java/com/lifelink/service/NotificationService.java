package com.lifelink.service;

import com.lifelink.model.BloodRequest;
import com.lifelink.model.Match;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fan-out for real-time events:
 * <ul>
 *   <li>STOMP topics for WebSocket clients ({@code /topic/requests},
 *       {@code /topic/matches}, {@code /user/queue/match-updates});</li>
 *   <li>Server-Sent Events for the bundled frontend ({@code /api/events});</li>
 *   <li>email for direct match proposals.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public static final String TOPIC_REQUESTS = "/topic/requests";
    public static final String TOPIC_MATCHES = "/topic/matches";

    private final SimpMessagingTemplate messagingTemplate;
    private final MailNotifier mailNotifier;

    /** keyed by authenticated email */
    private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String email) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L); // 30 min, client reconnects
        emitters.computeIfAbsent(email, k -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(email, emitter));
        emitter.onTimeout(() -> remove(email, emitter));
        emitter.onError(e -> remove(email, emitter));
        send(emitter, Map.of("type", "CONNECTED"));
        return emitter;
    }

    public void notifyNewRequest(BloodRequest request) {
        Map<String, Object> payload = Map.of(
                "type", "REQUEST_CREATED",
                "requestId", request.getId(),
                "bloodType", request.getBloodType().name(),
                "urgency", request.getUrgency().name());
        messagingTemplate.convertAndSend(TOPIC_REQUESTS, payload);
        broadcast(payload);
    }

    public void notifyMatchUpdate(Match match) {
        Map<String, Object> payload = Map.of(
                "type", "MATCH_UPDATED",
                "matchId", match.getId(),
                "status", match.getStatus().name(),
                "requestId", match.getRequest().getId());
        messagingTemplate.convertAndSend(TOPIC_MATCHES, payload);
        messagingTemplate.convertAndSendToUser(
                match.getDonor().getUser().getEmail(), "/queue/match-updates", payload);
        sendToUser(match.getDonor().getUser().getEmail(), payload);
        sendToUser(match.getRequest().getRequester().getEmail(), payload);
    }

    public void notifyMatchProposed(Match match) {
        notifyMatchUpdate(match);
        mailNotifier.sendMatchProposal(
                match.getDonor().getUser(),
                match.getRequest().getRequester().getEmail(),
                match.getRequest().getBloodType().name(),
                match.getDistanceKm());
    }

    private void broadcast(Map<String, Object> payload) {
        emitters.keySet().forEach(email -> sendToUser(email, payload));
    }

    private void sendToUser(String email, Map<String, Object> payload) {
        List<SseEmitter> userEmitters = emitters.getOrDefault(email, List.of());
        userEmitters.forEach(emitter -> send(emitter, payload));
    }

    private void send(SseEmitter emitter, Map<String, Object> payload) {
        try {
            emitter.send(SseEmitter.event().data(payload, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException ex) {
            emitter.complete();
        }
    }

    private void remove(String email, SseEmitter emitter) {
        List<SseEmitter> userEmitters = emitters.get(email);
        if (userEmitters != null) {
            userEmitters.remove(emitter);
            if (userEmitters.isEmpty()) {
                emitters.remove(email);
            }
        }
    }
}
