package tn.esprit.services;

import tn.esprit.entities.Transport;
import tn.esprit.entities.TransportSchedule;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Returns field-level errors so the UI can highlight specific fields.
 */
public class TransportValidator {

    // ── Transport validation ──────────────────────────────────────────────

    /**
     * Validates a Transport and returns a map of fieldName → errorMessage.
     * Empty map = valid. Each entry = one field that failed.
     */
    public static Map<String, String> validate(Transport t) {
        Map<String, String> errors = new LinkedHashMap<>();

        // Rule 1: type required and must be in allowed list
        if (t.getType() == null || t.getType().isBlank()) {
            errors.put("type", "Le type de transport est obligatoire.");
        } else {
            boolean found = false;
            for (String v : Transport.VALID_TYPES)
                if (v.equals(t.getType())) { found = true; break; }
            if (!found)
                errors.put("type", "Type invalide : " + t.getType());
        }

        // Rule 2: company name min 2 chars
        if (t.getCompanyName() == null || t.getCompanyName().trim().length() < 2)
            errors.put("companyName",
                    "Le nom de la compagnie doit contenir au moins 2 caractères.");

        // Rule 3: departure city required
        if (t.getDepartureCity() == null || t.getDepartureCity().trim().isEmpty())
            errors.put("departureCity", "La ville de départ est obligatoire.");

        // Rule 4: arrival city required
        if (t.getArrivalCity() == null || t.getArrivalCity().trim().isEmpty())
            errors.put("arrivalCity", "La ville d'arrivée est obligatoire.");

        // Rule 5: departure ≠ arrival
        if (t.getDepartureCity() != null && t.getArrivalCity() != null
                && !t.getDepartureCity().trim().isEmpty()
                && t.getDepartureCity().trim()
                .equalsIgnoreCase(t.getArrivalCity().trim()))
            errors.put("arrivalCity",
                    "Départ et arrivée ne peuvent pas être identiques.");

        // Rule 6: price > 0 and <= 10000
        if (t.getPrice() <= 0)
            errors.put("price", "Le prix doit être strictement supérieur à 0 €.");
        else if (t.getPrice() > 10000)
            errors.put("price", "Le prix ne peut pas dépasser 10 000 €.");

        // Rule 7: seats between 1 and 500
        if (t.getAvailableSeats() < 1 || t.getAvailableSeats() > 800)
            errors.put("availableSeats",
                    "Le nombre de sièges doit être compris entre 1 et 800.");

        // Rule 8: duration must be positive if provided
        if (t.getDurationMinutes() != null && t.getDurationMinutes() < 0)
            errors.put("durationMinutes", "La durée doit être positive.");

        return errors;
    }

    // ── Schedule validation ───────────────────────────────────────────────

    /**
     * Validates a schedule. Returns map of fieldName → errorMessage.
     */
    public static Map<String, String> validateSchedule(TransportSchedule s) {
        Map<String, String> errors = new LinkedHashMap<>();

        // Rule A: departure date cannot be in the past
        if (s.getDepartureDate() == null) {
            errors.put("departureDate", "La date de départ est obligatoire.");
        } else if (s.getDepartureDate().isBefore(LocalDate.now())) {
            errors.put("departureDate",
                    "La date de départ ne peut pas être dans le passé.");
        }

        // Rule B: arrival time must be AFTER departure time
        if (s.getDepartureTime() != null && s.getArrivalTime() != null) {
            if (!s.getArrivalTime().isAfter(s.getDepartureTime()))
                errors.put("arrivalTime",
                        "L'heure d'arrivée doit être postérieure à l'heure de départ.");
        }

        // Rule C: seats must be positive
        if (s.getAvailableSeats() < 1)
            errors.put("seats", "Le nombre de places doit être au moins 1.");

        return errors;
    }

    // ── Form parsing helpers (used by controller) ─────────────────────────

    public static double parsePrice(String raw) throws IllegalArgumentException {
        try {
            return Double.parseDouble(raw.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Prix invalide. Utilisez un nombre (ex: 250.00)");
        }
    }

    public static int parseSeats(String raw) throws IllegalArgumentException {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Nombre de places invalide. Utilisez un entier (ex: 80)");
        }
    }

    public static Integer parseDuration(String raw) throws IllegalArgumentException {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < 0) throw new IllegalArgumentException(
                    "La durée doit être positive.");
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Durée invalide. Utilisez un entier en minutes (ex: 120)");
        }
    }
}