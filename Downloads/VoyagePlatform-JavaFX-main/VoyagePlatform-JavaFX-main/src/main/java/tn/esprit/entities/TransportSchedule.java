package tn.esprit.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Extends BaseEntity → gets id, createdAt, updatedAt for free.
 */
public class TransportSchedule extends BaseEntity {

    public static final String[] VALID_STATUSES = {
            "scheduled", "delayed", "cancelled", "completed"
    };

    private int           transportId;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private int           availableSeats;
    private String        status;

    // ── Constructors ──────────────────────────────────────────────────────
    public TransportSchedule() {
        super();
        this.status = "scheduled";
    }

    public TransportSchedule(int id, int transportId,
                             LocalDateTime departureTime,
                             LocalDateTime arrivalTime,
                             int availableSeats, String status) {
        super();
        this.id             = id;
        this.transportId    = transportId;
        this.departureTime  = departureTime;
        this.arrivalTime    = arrivalTime;
        this.availableSeats = availableSeats;
        this.status         = status;
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    public String getStatusLabel() {
        return switch (status) {
            case "scheduled" -> "Programmé";
            case "delayed"   -> "Retardé";
            case "cancelled" -> "Annulé";
            case "completed" -> "Terminé";
            default          -> status;
        };
    }

    /**
     * Convenience: extracts the date from departureTime.
     * Used by UI filters that need a LocalDate (date pickers, comparisons).
     */
    public LocalDate getDepartureDate() {
        return departureTime != null ? departureTime.toLocalDate() : null;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────
    public int getTransportId()                        { return transportId; }
    public void setTransportId(int tid)                { this.transportId = tid; }

    public LocalDateTime getDepartureTime()            { return departureTime; }
    public void setDepartureTime(LocalDateTime t)      { this.departureTime = t; }

    public LocalDateTime getArrivalTime()              { return arrivalTime; }
    public void setArrivalTime(LocalDateTime t)        { this.arrivalTime = t; }

    public int getAvailableSeats()                     { return availableSeats; }
    public void setAvailableSeats(int s)               { this.availableSeats = s; }

    public String getStatus()                          { return status; }
    public void setStatus(String s)                    { this.status = s; }
}