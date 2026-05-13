package tn.esprit.services;

import tn.esprit.entities.Reservation;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Returns field-level errors for Reservation so the UI can highlight specific fields.
 */
public class ReservationValidator {

    public static Map<String, String> validate(Reservation r) {
        Map<String, String> errors = new LinkedHashMap<>();

        // Rule 1: voyageId must be selected
        if (r.getVoyageId() <= 0) {
            errors.put("voyageId", "Veuillez choisir un voyage.");
        }

        // Rule 2: nbPersonnes must be > 0 and reasonable max (e.g. 100)
        if (r.getNbPersonnes() <= 0) {
            errors.put("nbPersonnes", "Le nombre de personnes doit être supérieur à 0.");
        } else if (r.getNbPersonnes() > 100) {
            errors.put("nbPersonnes", "Le nombre de personnes ne peut pas dépasser 100.");
        }

        // Rule 3: Paiement must be selected
        if (r.getPaiement() == null || r.getPaiement().trim().isEmpty() || r.getPaiement().equals("Choisissez un mode de paiement")) {
            errors.put("paiement", "Veuillez choisir un mode de paiement.");
        }
        
        // Rule 4: Statut is usually auto-determined on creation, but if provided, must not be empty
        if (r.getStatut() == null || r.getStatut().trim().isEmpty()) {
            errors.put("statut", "Le statut est obligatoire.");
        }

        return errors;
    }

    public static int parseNbPersonnes(String raw) throws IllegalArgumentException {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Nombre de personnes invalide. Utilisez un entier (ex: 2)");
        }
    }
}
