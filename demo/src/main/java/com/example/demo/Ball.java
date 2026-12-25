package com.example.demo;
public class Ball {
    



    private int over;
    private int ball;
    private String batsman;
    private int runs;
    private String event;

    public Ball(int over, int ball, String batsman, int runs, String event) {
        this.over = over;
        this.ball = ball;
        this.batsman = batsman;
        this.runs = runs;
        this.event = event;
    }

    public int getOver() {
        return over;
    }

    public int getBall() {
        return ball;
    }

    public String getBatsman() {
        return batsman;
    }

    public int getRuns() {
        return runs;
    }

    public String getEvent() {
        return event;
    }
}

