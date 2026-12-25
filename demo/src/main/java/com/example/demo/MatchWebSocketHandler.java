package com.example.demo;

import java.io.IOException;
import java.net.URI;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions =
            ConcurrentHashMap.newKeySet();

    private final AtomicLong sequence = new AtomicLong(0);

    private final ConcurrentSkipListMap<Long, String> history =
            new ConcurrentSkipListMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        sessions.add(session);

        session.sendMessage(new TextMessage(
                "Connected to Krikbuzz Live WebSocket!"
        ));

        long since = getSinceSequence(session.getUri());

        for (String message : history.tailMap(since, false).values()) {
            session.sendMessage(new TextMessage(message));
        }
    }

    private long getSinceSequence(URI uri) {

        if (uri == null || uri.getQuery() == null) {
            return 0;
        }

        for (String parameter : uri.getQuery().split("&")) {
            if (parameter.startsWith("since=")) {
                try {
                    return Long.parseLong(parameter.substring(6));
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }

        return 0;
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            org.springframework.web.socket.CloseStatus status) {

        sessions.remove(session);
    }

    public void broadcastScore(String message) {

        long seq = sequence.incrementAndGet();

        String update = "SEQ:" + seq + " | " + message;

        history.put(seq, update);

        while (history.size() > 1000) {
            history.pollFirstEntry();
        }

        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(update));
                } catch (IOException e) {
                    sessions.remove(session);
                }
            }
        }
    }

    public void broadcastBall(Ball ball) {

        String message = "BALL UPDATE: Over "
                + ball.getOver()
                + ", Ball " + ball.getBall()
                + ", Batsman " + ball.getBatsman()
                + ", Runs " + ball.getRuns()
                + ", Event " + ball.getEvent();

        broadcastScore(message);
    }
}