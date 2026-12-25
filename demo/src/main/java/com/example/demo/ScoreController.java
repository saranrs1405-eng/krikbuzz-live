package com.example.demo;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;

@RestController
public class ScoreController {

    private final ScoreBroadcaster broadcaster;

    public ScoreController(ScoreBroadcaster broadcaster) {
        this.broadcaster = broadcaster;
    }

    @GetMapping("/api/score")
    public Map<String, Object> getScore() {
        return broadcaster.getLiveScore();
    }

    @GetMapping("/api/balls")
    public List<Ball> getBalls(
            @RequestParam(defaultValue = "0") int since) {
        return getSampleBalls(since);
    }

    @GetMapping("/api/matches/{id}/balls")
    public List<Ball> getMatchBalls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") int since) {
        return getSampleBalls(since);
    }

    private List<Ball> getSampleBalls(int since) {

        List<Ball> balls = List.of(
            new Ball(18, 1, "Virat Kohli", 1, "1 Run"),
            new Ball(18, 2, "Rohit Sharma", 4, "FOUR"),
            new Ball(18, 3, "Rohit Sharma", 0, "Dot Ball"),
            new Ball(18, 4, "Rohit Sharma", 2, "2 Runs"),
            new Ball(18, 5, "Virat Kohli", 6, "SIX"),
            new Ball(18, 6, "Virat Kohli", 1, "1 Run")
        );

        if (since < 0) {
            since = 0;
        }

        if (since >= balls.size()) {
            return List.of();
        }

        return balls.subList(since, balls.size());
    }

    @PostMapping("/api/matches/{id}/simulate")
    public ResponseEntity<String> simulateMatch(
            @PathVariable String id,
            HttpSession session) {

        String role = (String) session.getAttribute("role");

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Access denied. Admin only.");
        }

        broadcaster.sendScoreUpdate();

        return ResponseEntity.ok(
                "Match simulation update sent!"
        );
    }
}