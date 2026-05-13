package tn.esprit.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Reservation extends BaseEntity {

    // ── Voyage Module Fields ──────────────────────────────────────────────
    private int voyageId;
    private LocalDate date;
    private int nbPersonnes;
    private double total;
    private String paiement;
    private String statut;

    // ── Transport Module Fields ──────────────────────────────────────────
    private int transportId;
    private int scheduleId;
    private int userId;
    private int nbPlaces;

    public Reservation() {
        super();
    }

    public Reservation(int id, int voyageId, LocalDate date, int nbPersonnes, double total, String paiement, String statut, LocalDateTime createdAt, LocalDateTime updatedAt) {
        super();
        this.id = id;
        this.voyageId = voyageId;
        this.date = date;
        this.nbPersonnes = nbPersonnes;
        this.total = total;
        this.paiement = paiement;
        this.statut = statut;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ── Voyage Getters & Setters ─────────────────────────────────────────
    public int getVoyageId() { return voyageId; }
    public void setVoyageId(int voyageId) { this.voyageId = voyageId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public int getNbPersonnes() { return nbPersonnes; }
    public void setNbPersonnes(int nbPersonnes) { this.nbPersonnes = nbPersonnes; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public String getPaiement() { return paiement; }
    public void setPaiement(String paiement) { this.paiement = paiement; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    // ── Transport Getters & Setters ──────────────────────────────────────
    public int getTransportId() { return transportId; }
    public void setTransportId(int transportId) { this.transportId = transportId; }

    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getNbPlaces() { return nbPlaces; }
    public void setNbPlaces(int nbPlaces) { this.nbPlaces = nbPlaces; }

    // Alias used by Transport BookingDialog
    public double getTotalPrice() { return total; }

    @Override
    public String toString() {
        return String.format("Reservation{id=%d, voyageId=%d, date=%s, statut='%s', total=%.2f}",
                id, voyageId, date, statut, total);
    }
}