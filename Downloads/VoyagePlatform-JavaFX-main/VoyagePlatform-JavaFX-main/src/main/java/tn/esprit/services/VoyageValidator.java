package tn.esprit.services;

import tn.esprit.entities.Voyage;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class VoyageValidator {

    public static Map<String, String> validate(Voyage v) {
        Map<String, String> errors = new HashMap<>();

        if (v.getDestination() == null || v.getDestination().trim().isEmpty()) {
            errors.put("destination", "Veuillez saisir une destination valide.");
        }

        if (v.getPrice() <= 0) {
            errors.put("price", "Le prix doit être strictement supérieur à 0.");
        }

        if (v.getDeviseCible() == null || v.getDeviseCible().trim().isEmpty()) {
            errors.put("deviseCible", "Veuillez choisir une devise.");
        }

        if (v.getStartDate() == null) {
            errors.put("startDate", "La date de début est requise.");
        } else if (v.getStartDate().isBefore(LocalDateTime.now().minusDays(1))) {
            errors.put("startDate", "La date de début ne peut pas être dans le passé.");
        }

        if (v.getEndDate() == null) {
            errors.put("endDate", "La date de fin est requise.");
        } else if (v.getStartDate() != null && v.getEndDate().isBefore(v.getStartDate())) {
            errors.put("endDate", "La date de fin doit être ultérieure à la date de début.");
        }

        if (v.getDescription() == null || v.getDescription().trim().length() < 10) {
            errors.put("description", "La description doit contenir au moins 10 caractères.");
        }

        return errors;
    }
}
