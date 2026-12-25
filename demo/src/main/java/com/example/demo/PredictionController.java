package com.example.demo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PredictionController {

    private final Map<String, Map<String, String>> predictions =
            new ConcurrentHashMap<>();

    @PostMapping("/api/matches/{id}/predictions")
    public String submitPrediction(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {

        String userName = request.get("userName");
        String predictedTeam = request.get("predictedTeam");

        if (userName == null || predictedTeam == null) {
            return "Username and predicted team are required";
        }

        predictions.putIfAbsent(id, new ConcurrentHashMap<>());

        predictions.get(id).put(userName, predictedTeam);

        return "Prediction submitted successfully!";
    }

    @GetMapping("/api/matches/{id}/leaderboard")
    public Map<String, Integer> getLeaderboard(
            @PathVariable String id) {

        Map<String, Integer> leaderboard =
                new ConcurrentHashMap<>();

        Map<String, String> matchPredictions =
                predictions.getOrDefault(id, Map.of());

        for (String team : matchPredictions.values()) {
            leaderboard.merge(team, 1, Integer::sum);
        }

        return leaderboard;
    }
}