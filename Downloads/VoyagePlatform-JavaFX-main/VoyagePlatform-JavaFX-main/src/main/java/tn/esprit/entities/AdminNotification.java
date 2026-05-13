package tn.esprit.entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AdminNotification {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String nom;
    private final String prenom;
    private final LocalDateTime createdAt;

    public AdminNotification(String nom, String prenom, LocalDateTime createdAt) {
        this.nom = nom;
        this.prenom = prenom;
        this.createdAt = createdAt;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getFormattedCreatedAt() {
        return FORMATTER.format(createdAt);
    }

    public String getTitle() {
        return "Nouvel utilisateur créé : " + nom + " " + prenom;
    }

    public String getDescription() {
        return "Date de création : " + getFormattedCreatedAt();
    }
}
