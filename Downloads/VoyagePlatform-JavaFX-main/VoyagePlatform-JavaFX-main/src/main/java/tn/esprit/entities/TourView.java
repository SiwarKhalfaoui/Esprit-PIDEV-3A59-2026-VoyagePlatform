package tn.esprit.entities;

import java.time.LocalDateTime;

public class TourView {
    private int id;
    private int tourId;
    private LocalDateTime viewedAt;

    public TourView() {}

    public TourView(int tourId) {
        this.tourId = tourId;
        this.viewedAt = LocalDateTime.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getTourId() { return tourId; }
    public void setTourId(int tourId) { this.tourId = tourId; }

    public LocalDateTime getViewedAt() { return viewedAt; }
    public void setViewedAt(LocalDateTime viewedAt) { this.viewedAt = viewedAt; }
}
