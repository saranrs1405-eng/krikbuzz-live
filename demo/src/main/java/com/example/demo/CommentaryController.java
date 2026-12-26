package com.example.demo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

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

    // If Gemini reaches its quota, use fallback for 16 hours.
    private final AtomicLong geminiDisabledUntil = new AtomicLong(0);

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
            "You are an exciting professional cricket commentator. "
            + "Generate one short, natural and exciting live cricket "
            + "commentary sentence for this ball event: " + ball
            + ". Do not add explanations or labels.";

        if (System.currentTimeMillis() < geminiDisabledUntil.get()) {
            return ResponseEntity.ok(fallbackCommentary(ball));
        }

        return callGemini(prompt, fallbackCommentary(ball));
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
            "Current match information: "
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
            + " Answer the user's cricket question using the available "
            + "match information. Do not invent statistics. "
            + "If information is unavailable, say so. "
            + "User question: " + question;

        String fallback = fallbackMatchAnswer(question, score);

        if (System.currentTimeMillis() < geminiDisabledUntil.get()) {
            return ResponseEntity.ok(fallback);
        }

        return callGemini(prompt, fallback);
    }

    private ResponseEntity<String> callGemini(
            String prompt, String fallback) {

        try {
            if (apiKey == null || apiKey.isBlank()) {
                return ResponseEntity.ok(fallback);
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
                return ResponseEntity.ok(fallback);
            }

            List<?> candidates =
                    (List<?>) responseBody.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                return ResponseEntity.ok(fallback);
            }

            Map<?, ?> candidate = (Map<?, ?>) candidates.get(0);
            Map<?, ?> content = (Map<?, ?>) candidate.get("content");
            List<?> parts = (List<?>) content.get("parts");
            Map<?, ?> firstPart = (Map<?, ?>) parts.get(0);

            String answer = (String) firstPart.get("text");

            if (answer == null || answer.isBlank()) {
                return ResponseEntity.ok(fallback);
            }

            return ResponseEntity.ok(answer.trim());

        } catch (HttpStatusCodeException e) {

            if (e.getStatusCode().value() == 429) {
                geminiDisabledUntil.set(
                    System.currentTimeMillis()
                    + (16L * 60 * 60 * 1000)
                );
            }

            return ResponseEntity.ok(fallback);

        } catch (Exception e) {
            return ResponseEntity.ok(fallback);
        }
    }

    private String fallbackCommentary(String ball) {

        String event = ball.toLowerCase();

        if (event.contains("wicket") || event.contains("out")) {
            return "OUT! A huge breakthrough for the bowling side! "
                    + "The pressure is building in this exciting contest!";
        }

        if (event.contains("six") || event.contains("6 runs")
                || event.contains("runs: 6")) {
            return "SIX! What a magnificent hit! The ball sails over "
                    + "the boundary and the crowd is on its feet!";
        }

        if (event.contains("four") || event.contains("boundary")
                || event.contains("4 runs")
                || event.contains("runs: 4")) {
            return "FOUR! Beautiful timing! The ball races away "
                    + "to the boundary!";
        }

        if (event.contains("dot ball") || event.contains("no run")) {
            return "A dot ball! Excellent bowling and pressure "
                    + "building on the batter!";
        }

        if (event.contains("2 runs") || event.contains("runs: 2")) {
            return "Good running between the wickets! Two runs "
                    + "added to the total!";
        }

        if (event.contains("3 runs") || event.contains("runs: 3")) {
            return "They come back for three! Excellent running "
                    + "between the wickets!";
        }

        if (event.contains("1 run") || event.contains("runs: 1")) {
            return "A quick single! The batters keep the scoreboard "
                    + "moving!";
        }

        return "Another delivery in this exciting contest! "
                + "The action continues as the innings moves forward!";
    }

    private String fallbackMatchAnswer(
            String question, Map<String, Object> score) {

        String q = question.toLowerCase();

        String team = String.valueOf(score.get("team"));
        String opponent = String.valueOf(score.get("opponent"));
        String runs = String.valueOf(score.get("runs"));
        String wickets = String.valueOf(score.get("wickets"));
        String overs = String.valueOf(score.get("overs"));
        String runRate = String.valueOf(score.get("runRate"));
        String status = String.valueOf(score.get("status"));

        if (q.contains("score") || q.contains("run")) {
            return "Current score: " + team + " are "
                    + runs + "/" + wickets + " in "
                    + overs + " overs. Run rate: " + runRate + ".";
        }

        if (q.contains("wicket")) {
            return team + " have lost " + wickets
                    + " wickets so far in " + overs + " overs.";
        }

        if (q.contains("over")) {
            return team + " have completed " + overs
                    + " overs. Current score: "
                    + runs + "/" + wickets + ".";
        }

        if (q.contains("rate")) {
            return "The current run rate is " + runRate
                    + " runs per over.";
        }

        if (q.contains("team") || q.contains("playing")
                || q.contains("opponent")) {
            return team + " are playing against " + opponent
                    + ". Match status: " + status + ".";
        }

        return "Based on the available match information, "
                + team + " are " + runs + "/" + wickets
                + " in " + overs + " overs against " + opponent
                + ". Current run rate: " + runRate
                + ". Match status: " + status + ".";
    }
}