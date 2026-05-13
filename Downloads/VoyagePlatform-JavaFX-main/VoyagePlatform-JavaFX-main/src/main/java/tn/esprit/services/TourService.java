package tn.esprit.services;

import tn.esprit.entities.Guide;
import tn.esprit.entities.Tour;
import tn.esprit.entities.TourCategory;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TourService {

    // ── CREATE ─────────────────────────────────────────────────────────────

    public void add(Tour tour) throws SQLException {
        if (existsByTitle(tour.getTitle(), -1)) {
            throw new IllegalArgumentException(
                    "A tour titled \"" + tour.getTitle() + "\" already exists.");
        }

        // pidev tour table has no image_path column — images live in tour_photo
        String sql = "INSERT INTO tour (title, description, price, duration, location, " +
                "is_active, guide_id, category_id, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())";

        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString (1, tour.getTitle());
            ps.setString (2, tour.getDescription());
            ps.setDouble (3, tour.getPrice());
            ps.setInt    (4, tour.getDuration());
            ps.setString (5, tour.getLocation());
            ps.setBoolean(6, tour.isActive());
            ps.setInt    (7, tour.getGuide().getId());
            ps.setInt    (8, tour.getCategory().getId());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) tour.setId(keys.getInt(1));
            }
        }
    }

    // ── READ ALL ───────────────────────────────────────────────────────────

    public List<Tour> findAll() throws SQLException {
        // pidev guide: first_name + last_name (no full_name), photo (not image_path)
        String sql = "SELECT t.*, " +
                "g.id AS g_id, " +
                "CONCAT(COALESCE(g.first_name,''), ' ', COALESCE(g.last_name,'')) AS full_name, " +
                "g.email, g.phone, g.photo AS g_image, " +
                "c.id AS c_id, c.name AS cat_name, c.min_price, c.max_price " +
                "FROM tour t " +
                "JOIN guide g ON g.id = t.guide_id " +
                "JOIN tour_category c ON c.id = t.category_id " +
                "ORDER BY t.created_at DESC";

        List<Tour> list = new ArrayList<>();
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── READ ONE ───────────────────────────────────────────────────────────

    public Tour findById(int id) throws SQLException {
        String sql = "SELECT t.*, " +
                "g.id AS g_id, " +
                "CONCAT(COALESCE(g.first_name,''), ' ', COALESCE(g.last_name,'')) AS full_name, " +
                "g.email, g.phone, g.photo AS g_image, " +
                "c.id AS c_id, c.name AS cat_name, c.min_price, c.max_price " +
                "FROM tour t " +
                "JOIN guide g ON g.id = t.guide_id " +
                "JOIN tour_category c ON c.id = t.category_id " +
                "WHERE t.id = ?";

        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────

    public void update(Tour tour) throws SQLException {
        if (existsByTitle(tour.getTitle(), tour.getId())) {
            throw new IllegalArgumentException(
                    "Another tour titled \"" + tour.getTitle() + "\" already exists.");
        }

        // pidev tour table has no image_path column
        String sql = "UPDATE tour SET title=?, description=?, price=?, duration=?, " +
                "location=?, is_active=?, guide_id=?, category_id=? WHERE id=?";

        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString (1, tour.getTitle());
            ps.setString (2, tour.getDescription());
            ps.setDouble (3, tour.getPrice());
            ps.setInt    (4, tour.getDuration());
            ps.setString (5, tour.getLocation());
            ps.setBoolean(6, tour.isActive());
            ps.setInt    (7, tour.getGuide().getId());
            ps.setInt    (8, tour.getCategory().getId());
            ps.setInt    (9, tour.getId());
            ps.executeUpdate();
        }
    }

    // ── DELETE ─────────────────────────────────────────────────────────────

    public void delete(int id) throws SQLException {
        // Must delete child photos first due to foreign key constraint
        new TourPhotoService().deleteAllForTour(id);

        String sql = "DELETE FROM tour WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ── EXISTENCE CHECK ────────────────────────────────────────────────────

    public boolean existsByTitle(String title, int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tour WHERE LOWER(title) = LOWER(?) AND id != ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, title.trim());
            ps.setInt   (2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // ── HELPER QUERIES ─────────────────────────────────────────────────────

    public List<TourCategory> findAllCategories() throws SQLException {
        List<TourCategory> list = new ArrayList<>();
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM tour_category ORDER BY name")) {
            while (rs.next()) {
                list.add(new TourCategory(
                        rs.getInt   ("id"),
                        rs.getString("name"),
                        rs.getDouble("min_price"),
                        rs.getDouble("max_price")));
            }
        }
        return list;
    }

    public List<Guide> findAllGuides() throws SQLException {
        List<Guide> list = new ArrayList<>();
        // pidev: first_name + last_name (no full_name), photo (not image_path)
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM guide ORDER BY first_name")) {
            while (rs.next()) {
                String firstName = rs.getString("first_name");
                String lastName  = rs.getString("last_name");
                String fullName  = (firstName != null ? firstName : "") +
                        (lastName != null && !lastName.isBlank() ? " " + lastName : "");
                list.add(new Guide(
                        rs.getInt("id"),
                        fullName.trim(),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("photo"))); // imagePath ← photo
            }
        }
        return list;
    }

    public List<Tour> getTrendingTours(int limit) throws SQLException {
        String sql = "SELECT t.*, " +
                "g.id AS g_id, " +
                "CONCAT(COALESCE(g.first_name,''), ' ', COALESCE(g.last_name,'')) AS full_name, " +
                "g.email, g.phone, g.photo AS g_image, " +
                "c.id AS c_id, c.name AS cat_name, c.min_price, c.max_price " +
                "FROM tour t " +
                "JOIN guide g ON g.id = t.guide_id " +
                "JOIN tour_category c ON c.id = t.category_id " +
                "WHERE t.is_active = true " +
                "ORDER BY t.created_at DESC LIMIT ?";
        List<Tour> list = new ArrayList<>();
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Tour> getMostBookedTours(int limit) throws SQLException {
        return getTrendingTours(limit);
    }

    public List<Guide> findAvailableGuides(java.time.LocalDate date, java.time.LocalTime time) throws SQLException {
        return findAllGuides();
    }

    // ── PRIVATE MAPPER ─────────────────────────────────────────────────────

    private Tour mapRow(ResultSet rs) throws SQLException {
        Guide guide = new Guide(
                rs.getInt   ("g_id"),
                rs.getString("full_name").trim(), // fullName  ← CONCAT(first_name, last_name)
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("g_image"));          // imagePath ← photo (aliased as g_image)

        TourCategory category = new TourCategory(
                rs.getInt   ("c_id"),
                rs.getString("cat_name"),
                rs.getDouble("min_price"),
                rs.getDouble("max_price"));

        Tour t = new Tour();
        t.setId         (rs.getInt    ("id"));
        t.setTitle      (rs.getString ("title"));
        t.setDescription(rs.getString ("description"));
        t.setPrice      (rs.getDouble ("price"));
        t.setDuration   (rs.getInt    ("duration"));
        t.setLocation   (rs.getString ("location"));
        t.setActive     (rs.getBoolean("is_active"));
        t.setGuide      (guide);
        t.setCategory   (category);
        // pidev tour table has no image_path — imagePath stays null,
        // photos are loaded separately via TourPhotoService.findByTourId()

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) t.setCreatedAt(ts.toLocalDateTime());

        return t;
    }
}