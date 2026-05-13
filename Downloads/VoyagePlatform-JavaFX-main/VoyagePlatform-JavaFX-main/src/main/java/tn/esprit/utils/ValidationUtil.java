package tn.esprit.utils;

import java.util.ArrayList;
import java.util.List;


public class ValidationUtil {

    // ── TOUR ───────────────────────────────────────────────────────────────

    public static List<String> validateTour(
            String title, String description,
            String priceStr, String durationStr,
            String location,
            double priceMin, double priceMax,
            Object guide, Object category) {

        List<String> errors = new ArrayList<>();

        // Title: required, 3–150 chars
        if (isBlank(title)) {
            errors.add("Title is required.");
        } else if (title.trim().length() < 3) {
            errors.add("Title must be at least 3 characters.");
        } else if (title.trim().length() > 150) {
            errors.add("Title must not exceed 150 characters.");
        }

        // Description: required, min 20 chars
        if (isBlank(description)) {
            errors.add("Description is required.");
        } else if (description.trim().length() < 20) {
            errors.add("Description must be at least 20 characters.");
        }

        // Price: required, numeric, positive, within category range
        if (isBlank(priceStr)) {
            errors.add("Price is required.");
        } else {
            try {
                double price = Double.parseDouble(priceStr.trim());
                if (price <= 0) {
                    errors.add("Price must be greater than 0.");
                } else if (priceMax > 0 && (price < priceMin || price > priceMax)) {
                    errors.add(String.format(
                            "Price must be between %.2f and %.2f TND for this category.",
                            priceMin, priceMax));
                }
            } catch (NumberFormatException e) {
                errors.add("Price must be a valid number.");
            }
        }

        // Duration: required, positive integer
        if (isBlank(durationStr)) {
            errors.add("Duration is required.");
        } else {
            try {
                int duration = Integer.parseInt(durationStr.trim());
                if (duration <= 0) errors.add("Duration must be greater than 0 days.");
            } catch (NumberFormatException e) {
                errors.add("Duration must be a whole number (days).");
            }
        }

        // Location: required, 2–150 chars
        if (isBlank(location)) {
            errors.add("Location is required.");
        } else if (location.trim().length() < 2) {
            errors.add("Location must be at least 2 characters.");
        } else if (location.trim().length() > 150) {
            errors.add("Location must not exceed 150 characters.");
        }

        // Relations
        if (guide    == null) errors.add("Guide is required.");
        if (category == null) errors.add("Category is required.");

        return errors;
    }

    // ── GUIDE ──────────────────────────────────────────────────────────────

    public static List<String> validateGuide(
            String fullName, String email, String phone) {

        List<String> errors = new ArrayList<>();

        // Full name: required, 2–150 chars
        if (isBlank(fullName)) {
            errors.add("Full name is required.");
        } else if (fullName.trim().length() < 2) {
            errors.add("Full name must be at least 2 characters.");
        } else if (fullName.trim().length() > 150) {
            errors.add("Full name must not exceed 150 characters.");
        }

        // Email: required, must contain @
        if (isBlank(email)) {
            errors.add("Email is required.");
        } else if (!email.contains("@") || !email.contains(".")) {
            errors.add("Email must be a valid address (e.g. ali@tourapp.tn).");
        } else if (email.trim().length() > 150) {
            errors.add("Email must not exceed 150 characters.");
        }

        // Phone: required, min 8 chars
        if (isBlank(phone)) {
            errors.add("Phone is required.");
        } else if (phone.trim().length() < 8) {
            errors.add("Phone must be at least 8 characters.");
        }

        return errors;
    }

    // ── CATEGORY ───────────────────────────────────────────────────────────

    public static List<String> validateCategory(
            String name, String minPriceStr, String maxPriceStr) {

        List<String> errors = new ArrayList<>();
        double min = -1, max = -1;

        // Name: required, 2–100 chars
        if (isBlank(name)) {
            errors.add("Category name is required.");
        } else if (name.trim().length() < 2) {
            errors.add("Category name must be at least 2 characters.");
        } else if (name.trim().length() > 100) {
            errors.add("Category name must not exceed 100 characters.");
        }

        // Min price: required, numeric, >= 0
        if (isBlank(minPriceStr)) {
            errors.add("Min price is required.");
        } else {
            try {
                min = Double.parseDouble(minPriceStr.trim());
                if (min < 0) errors.add("Min price must be 0 or greater.");
            } catch (NumberFormatException e) {
                errors.add("Min price must be a valid number.");
            }
        }

        // Max price: required, numeric, > 0
        if (isBlank(maxPriceStr)) {
            errors.add("Max price is required.");
        } else {
            try {
                max = Double.parseDouble(maxPriceStr.trim());
                if (max <= 0) errors.add("Max price must be greater than 0.");
            } catch (NumberFormatException e) {
                errors.add("Max price must be a valid number.");
            }
        }

        // Max must be >= min
        if (min >= 0 && max >= 0 && max < min) {
            errors.add("Max price must be greater than or equal to Min price.");
        }

        return errors;
    }

    // ── HELPERS ────────────────────────────────────────────────────────────

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Joins error list into a bullet-point string for display. */
    public static String formatErrors(List<String> errors) {
        StringBuilder sb = new StringBuilder();
        for (String e : errors) sb.append("• ").append(e).append("\n");
        return sb.toString().trim();
    }
}
