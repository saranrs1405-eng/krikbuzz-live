package com.example.demo;

import java.util.Map;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ScoreBroadcaster {

    private final MatchWebSocketHandler handler;

    private int runs = 156;
    private int wickets = 3;
    private int ballNumber = 3;
    private int overNumber = 18;

    public ScoreBroadcaster(MatchWebSocketHandler handler) {
        this.handler = handler;
    }

    @Scheduled(fixedRate = 5000)
    public synchronized void sendScoreUpdate() {

        String batsman = ballNumber % 2 == 0
                ? "Rohit Sharma" : "Virat Kohli";

        int ballRuns = ballNumber % 6 == 0 ? 4
                : ballNumber % 3 == 0 ? 0 : 1;

        String event = ballRuns == 4 ? "FOUR"
                : ballRuns == 0 ? "Dot Ball" : ballRuns + " Runs";

        runs += ballRuns;

        Ball ball = new Ball(
                overNumber,
                ballNumber,
                batsman,
                ballRuns,
                event
        );

        handler.broadcastBall(ball);

        ballNumber++;

        if (ballNumber > 6) {
            ballNumber = 1;
            overNumber++;
        }
    }

    public synchronized Map<String, Object> getLiveScore() {

        String overs = (overNumber - 1) + "." + (ballNumber - 1);

        double completedOvers =
                (overNumber - 1) + (ballNumber - 1) / 6.0;

        double runRate = completedOvers > 0
                ? runs / completedOvers : 0;

        return Map.of(
                "team", "India",
                "opponent", "Australia",
                "runs", runs,
                "wickets", wickets,
                "overs", overs,
                "runRate", Math.round(runRate * 100.0) / 100.0,
                "status", "Live Simulation"
        );
    }
}