package tn.esprit.entities;

import java.time.LocalDate;
import java.time.LocalTime;

public class GuideAvailability {

    private int id;
    private int guideId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private int maxPeople = 1;
    private boolean isAvailable = true;

    // Relational/Transient Fields
    private Guide guide;
    private int bookedPeople = 0;

    public GuideAvailability() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getGuideId() { return guideId; }
    public void setGuideId(int guideId) { this.guideId = guideId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public int getMaxPeople() { return maxPeople; }
    public void setMaxPeople(int maxPeople) { this.maxPeople = maxPeople; }

    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }

    public Guide getGuide() { return guide; }
    public void setGuide(Guide guide) { this.guide = guide; }

    public int getBookedPeople() { return bookedPeople; }
    public void setBookedPeople(int bookedPeople) { this.bookedPeople = bookedPeople; }

    public int getRemainingSpots() {
        return Math.max(0, maxPeople - bookedPeople);
    }

    public boolean isFull() {
        return getRemainingSpots() == 0;
    }

    public String getFormattedSlot() {
        return (startTime != null ? startTime.toString() : "--:--") + " - " +
               (endTime != null ? endTime.toString() : "--:--");
    }

    @Override
    public String toString() {
        return date + " " + getFormattedSlot() + " (" + getRemainingSpots() + " spots left)";
    }
}
