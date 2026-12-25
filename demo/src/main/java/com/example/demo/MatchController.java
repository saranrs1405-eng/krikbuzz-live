package com.example.demo;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MatchController {

    @GetMapping("/api/health")
    public String health() {
        return "Krikbuzz Live API is running!";
    }

    @GetMapping("/api/matches")
    public List<Map<String, String>> getMatches() {

        return List.of(
            Map.of(
                "team1", "India",
                "team2", "Australia",
                "status", "Live"
            ),
            Map.of(
                "team1", "England",
                "team2", "South Africa",
                "status", "Upcoming"
            )
        );
    }
}