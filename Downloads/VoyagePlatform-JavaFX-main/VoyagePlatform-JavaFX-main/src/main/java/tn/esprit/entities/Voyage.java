package tn.esprit.entities;

import java.time.LocalDateTime;

public class Voyage extends BaseEntity {
    private String destination;
    private double price;
    private String deviseCible;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private String description;

    public Voyage() {}

    public Voyage(int id, String destination, double price, String deviseCible, LocalDateTime startDate, LocalDateTime endDate, String description) {
        this.id = id;
        this.destination = destination;
        this.price = price;
        this.deviseCible = deviseCible;
        this.startDate = startDate;
        this.endDate = endDate;
        this.description = description;
    }

    // Secondary constructor for relations
    public Voyage(int id, String destination, double price) {
        this.id = id;
        this.destination = destination;
        this.price = price;
    }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getDeviseCible() { return deviseCible; }
    public void setDeviseCible(String deviseCible) { this.deviseCible = deviseCible; }

    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }

    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return destination;
    }
}
