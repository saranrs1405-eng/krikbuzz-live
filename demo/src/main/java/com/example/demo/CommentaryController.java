package com.example.demo;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@RestController
public class CommentaryController {

    private final String apiKey = System.getenv("GEMINI_API_KEY");

    private final ScoreBroadcaster broadcaster;

    private final String url =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent";

    public CommentaryController(ScoreBroadcaster broadcaster) {
        this.broadcaster = broadcaster;
    }

    @PostMapping("/api/matches/{id}/commentary")
    public ResponseEntity<String> generateCommentary(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {

        String ball = request.get("ball");

        if (ball == null || ball.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Ball details are required");
        }

        String prompt =
            "You are an exciting cricket commentator. "
            + "Generate short, natural live cricket commentary for: "
            + ball;

        return callGemini(prompt);
    }

    @PostMapping("/api/matches/{id}/ask")
    public ResponseEntity<String> askMatch(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Please enter a question");
        }

        Map<String, Object> score = broadcaster.getLiveScore();

        String matchContext =
            "Current live match information: "
            + "Team: " + score.get("team")
            + ", Opponent: " + score.get("opponent")
            + ", Runs: " + score.get("runs")
            + ", Wickets: " + score.get("wickets")
            + ", Overs: " + score.get("overs")
            + ", Run rate: " + score.get("runRate")
            + ", Status: " + score.get("status");

        String prompt =
            "You are Krikbuzz Live AI Match Assistant. "
            + matchContext
            + " Answer the user's cricket question using this live "
            + "match information. Do not invent statistics. "
            + "If information is unavailable, say so. "
            + "User question: " + question;

        return callGemini(prompt);
    }

    private ResponseEntity<String> callGemini(String prompt) {
        try {
            if (apiKey == null || apiKey.isBlank()) {
                return ResponseEntity.internalServerError()
                        .body("Gemini API key is not configured");
            }

            Map<String, Object> body = Map.of(
                "contents", new Object[] {
                    Map.of("parts", new Object[] {
                        Map.of("text", prompt)
                    })
                }
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", apiKey);

            HttpEntity<Map<String, Object>> entity =
                    new HttpEntity<>(body, headers);

            RestTemplate restTemplate = new RestTemplate();

            ResponseEntity<Map> response =
                    restTemplate.postForEntity(url, entity, Map.class);

            Map<?, ?> responseBody = response.getBody();

            if (responseBody == null) {
                return ResponseEntity.internalServerError()
                        .body("Empty Gemini response");
            }

            List<?> candidates =
                    (List<?>) responseBody.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                return ResponseEntity.internalServerError()
                        .body("No AI response generated");
            }

            Map<?, ?> candidate = (Map<?, ?>) candidates.get(0);
            Map<?, ?> content = (Map<?, ?>) candidate.get("content");
            List<?> parts = (List<?>) content.get("parts");
            Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);

            String answer = (String) firstPart.get("text");

            return ResponseEntity.ok(answer);

        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode())
                    .body("Gemini API error: "
                            + e.getResponseBodyAsString());

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body("Error: " + e.getMessage());
        }
    }
}