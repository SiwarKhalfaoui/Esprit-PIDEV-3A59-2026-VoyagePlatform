package tn.esprit.services;

import tn.esprit.entities.TourCategory;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class CategoryService {

    // ── CREATE ─────────────────────────────────────────────────────────────

    /**
     * Inserts a new category.
     * @throws IllegalArgumentException if category name already exists
     */
    public void add(TourCategory category) throws SQLException {
        if (existsByName(category.getName(), -1)) {
            throw new IllegalArgumentException(
                    "A category named \"" + category.getName() + "\" already exists.");
        }

        String sql = "INSERT INTO tour_category (name, min_price, max_price) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, category.getName().trim());
            ps.setDouble(2, category.getMinPrice());
            ps.setDouble(3, category.getMaxPrice());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) category.setId(keys.getInt(1));
            }
        }
    }

    // ── READ ALL ───────────────────────────────────────────────────────────

    /** Returns all categories ordered by name. */
    public List<TourCategory> findAll() throws SQLException {
        List<TourCategory> list = new ArrayList<>();
        String sql = "SELECT * FROM tour_category ORDER BY name";
        try (Statement st = DatabaseConnection.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    // ── READ ONE ───────────────────────────────────────────────────────────

    /** Returns a single category by ID, or null if not found. */
    public TourCategory findById(int id) throws SQLException {
        String sql = "SELECT * FROM tour_category WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────

    /**
     * Updates an existing category.
     * @throws IllegalArgumentException if another category already has the same name
     */
    public void update(TourCategory category) throws SQLException {
        if (existsByName(category.getName(), category.getId())) {
            throw new IllegalArgumentException(
                    "Another category named \"" + category.getName() + "\" already exists.");
        }

        String sql = "UPDATE tour_category SET name=?, min_price=?, max_price=? WHERE id=?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, category.getName().trim());
            ps.setDouble(2, category.getMinPrice());
            ps.setDouble(3, category.getMaxPrice());
            ps.setInt   (4, category.getId());
            ps.executeUpdate();
        }
    }

    // ── DELETE ─────────────────────────────────────────────────────────────

    /** Deletes a category by ID. */
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM tour_category WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ── EXISTENCE CHECK ────────────────────────────────────────────────────

    /**
     * Returns true if a category with this name exists,
     * excluding the category with excludeId (used for update).
     * Pass excludeId = -1 when adding new.
     */
    public boolean existsByName(String name, int excludeId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM tour_category WHERE LOWER(name) = LOWER(?) AND id != ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, name.trim());
            ps.setInt   (2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // ── PRIVATE MAPPER ─────────────────────────────────────────────────────

    private TourCategory mapRow(ResultSet rs) throws SQLException {
        return new TourCategory(
                rs.getInt   ("id"),
                rs.getString("name"),
                rs.getDouble("min_price"),
                rs.getDouble("max_price"));
    }
}
