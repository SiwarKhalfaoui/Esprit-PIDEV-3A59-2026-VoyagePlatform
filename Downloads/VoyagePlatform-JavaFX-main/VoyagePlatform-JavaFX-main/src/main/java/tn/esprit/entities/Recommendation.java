package tn.esprit.entities;

import java.time.LocalDateTime;

public class Recommendation {
    public Recommendation() {}

    private int id;
    //private User user;
    private Destination destination;
    private double score;
    private String reason;
    private LocalDateTime createdAt;


    public Recommendation(int id, Destination destination, double score, String reason) {
        this.id = id;
        //this.user = user;
        this.destination = destination;
        this.score = score;
        this.reason = reason;
        this.createdAt = LocalDateTime.now();
    }


    public int getId() { return id; }
    //public User getUser() { return user; }
    public Destination getDestination() { return destination; }
    public double getScore() { return score; }
    public String getReason() { return reason; }

    public void setId(int id) {
        this.id = id;
    }

    public void setDestination(Destination destination) {
        this.destination = destination;
    }
    public void setScore(double score) { this.score = score; }
    public void setReason(String reason) { this.reason = reason; }
}
