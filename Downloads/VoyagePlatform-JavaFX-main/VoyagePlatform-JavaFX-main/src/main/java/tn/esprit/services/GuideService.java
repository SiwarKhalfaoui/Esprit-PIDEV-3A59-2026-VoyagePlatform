package tn.esprit.services;

import tn.esprit.entities.Guide;
import tn.esprit.utils.DatabaseConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GuideService {

    // ── Symfony uploads path — change this to your actual Symfony project location ──
    private static final String SYMFONY_UPLOADS_PATH =
            "C:\\Users\\YatoSama\\Desktop\\projet Pi\\Esprit-PIDEV-3A59-2026-VoyagePlatform\\public\\uploads\\guides\\";

    // ── COPY IMAGE TO SYMFONY UPLOADS ─────────────────────────────────────────

    private String copyImageToSymfony(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) return imagePath;

        File src = new File(imagePath);
        if (!src.exists()) return imagePath;

        try {
            // Create uploads directory if it doesn't exist
            File uploadDir = new File(SYMFONY_UPLOADS_PATH);
            if (!uploadDir.exists()) uploadDir.mkdirs();

            // Clean filename — remove spaces and special characters
            String originalName = src.getName();
            String cleanName = originalName
                    .replaceAll("\\s+", "_")         // spaces → underscore
                    .replaceAll("[()\\[\\]]", "")    // remove parentheses
                    .replaceAll("[^a-zA-Z0-9._-]", ""); // remove other special chars

            File dest = new File(SYMFONY_UPLOADS_PATH + cleanName);
            Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

            // Return only the clean filename (Symfony stores relative path)
            return cleanName;
        } catch (Exception e) {
            System.err.println("Failed to copy image to Symfony: " + e.getMessage());
            return imagePath;
        }
    }

    // ── CREATE ─────────────────────────────────────────────────────────────

    public void add(Guide guide) throws SQLException {
        if (existsByEmail(guide.getEmail(), -1)) {
            throw new IllegalArgumentException(
                    "A guide with email \"" + guide.getEmail() + "\" already exists.");
        }

        // Copy image to Symfony uploads folder and get clean filename
        String photoFileName = copyImageToSymfony(guide.getImagePath());

        // Hash password with bcrypt (same as Symfony) so login works from both apps
        String hashedPassword = BCrypt.hashpw("default123", BCrypt.gensalt(13));

        String sql = "INSERT INTO guide (first_name, last_name, email, phone, photo, bio, languages, username, password, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, guide.getFullName());
            ps.setString(2, "");
            ps.setString(3, guide.getEmail());
            ps.setString(4, guide.getPhone());
            ps.setString(5, photoFileName != null ? photoFileName : "");
            ps.setString(6, "");               // bio — required by pidev DB, not in UI
            ps.setString(7, "");               // languages — required by pidev DB, not in UI
            ps.setString(8, guide.getEmail()); // username defaults to email
            ps.setString(9, hashedPassword);   // bcrypt hashed password
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) guide.setId(keys.getInt(1));
            }
        }
    }

    // ── READ ALL ───────────────────────────────────────────────────────────

    public List<Guide> findAll() throws SQLException {
        List<Guide> list = new ArrayList<>();
        String sql = "SELECT * FROM guide ORDER BY first_name";
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── READ ONE ───────────────────────────────────────────────────────────

    public Guide findById(int id) throws SQLException {
        String sql = "SELECT * FROM guide WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────

    public void update(Guide guide) throws SQLException {
        if (existsByEmail(guide.getEmail(), guide.getId())) {
            throw new IllegalArgumentException(
                    "Another guide with email \"" + guide.getEmail() + "\" already exists.");
        }

        // Copy image to Symfony uploads folder and get clean filename
        String photoFileName = copyImageToSymfony(guide.getImagePath());

        String sql = "UPDATE guide SET first_name=?, email=?, phone=?, photo=? WHERE id=?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, guide.getFullName());
            ps.setString(2, guide.getEmail());
            ps.setString(3, guide.getPhone());
            ps.setString(4, photoFileName); // maps to pidev column: photo
            ps.setInt   (5, guide.getId());
            ps.executeUpdate();
        }
    }

    // ── DELETE ─────────────────────────────────────────────────────────────

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM guide WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ── EXISTENCE CHECK ────────────────────────────────────────────────────

    public boolean existsByEmail(String email, int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM guide WHERE email = ? AND id != ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            ps.setInt   (2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // ── AUTHENTICATE ───────────────────────────────────────────────────────
    // Supports BOTH:
    //   - Symfony-created guides: bcrypt hash ($2y$...)
    //   - JavaFX-created guides (old): plain text
    // New JavaFX guides now also use bcrypt so both apps work seamlessly.

    public Guide authenticate(String email, String password) throws SQLException {
        String sql = "SELECT * FROM guide WHERE email = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String stored = rs.getString("password");
                    if (stored == null) return null;

                    boolean match;
                    if (stored.startsWith("$2y$") || stored.startsWith("$2a$")) {
                        // Symfony bcrypt hash
                        // Replace $2y$ with $2a$ for jBCrypt compatibility
                        String compatible = stored.replace("$2y$", "$2a$");
                        match = BCrypt.checkpw(password, compatible);
                    } else {
                        // Legacy plain text password (old JavaFX guides)
                        match = stored.equals(password);
                    }

                    if (match) return mapRow(rs);
                }
            }
        }
        return null;
    }

    // ── PRIVATE MAPPER ─────────────────────────────────────────────────────

    private Guide mapRow(ResultSet rs) throws SQLException {
        String firstName = rs.getString("first_name");
        String lastName  = rs.getString("last_name");
        String fullName  = (firstName != null ? firstName : "") +
                (lastName != null && !lastName.isBlank() ? " " + lastName : "");

        return new Guide(
                rs.getInt   ("id"),
                fullName.trim(),            // fullName  ← first_name + last_name
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("photo"));     // imagePath ← photo
    }
}