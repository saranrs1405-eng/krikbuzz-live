package com.example.demo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    private final Map<String, List<String>> chats =
            new ConcurrentHashMap<>();

    private final Map<String, Long> lastMessageTime =
            new ConcurrentHashMap<>();

    private final Set<String> blockedWords = Set.of(
            "abuseword1",
            "abuseword2",
            "badword"
    );

    @PostMapping("/api/matches/{id}/chat")
    public String sendMessage(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {

        String userName = request.get("userName");
        String message = request.get("message");

        if (userName == null || message == null
                || userName.isBlank() || message.isBlank()) {
            return "Username and message are required";
        }

        String lowerMessage = message.toLowerCase();

        for (String word : blockedWords) {
            if (lowerMessage.contains(word)) {
                return "Message blocked by moderation!";
            }
        }

        String key = id + ":" + userName;
        long now = System.currentTimeMillis();

        Long previous = lastMessageTime.get(key);

        if (previous != null && now - previous < 5000) {
            return "Please wait before sending another message";
        }

        chats.putIfAbsent(id, new ArrayList<>());
        chats.get(id).add(userName + ": " + message);
        lastMessageTime.put(key, now);

        return "Message sent successfully!";
    }

    @GetMapping("/api/matches/{id}/chat")
    public List<String> getMessages(@PathVariable String id) {
        return chats.getOrDefault(id, List.of());
    }
}