package tn.esprit.services;

import tn.esprit.entities.Destination;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DestinationService {

    private Connection getConnection() {
        return DatabaseConnection.getInstance().getConnection();
    }

    // ========== CREATE ==========

    public void insert(Destination destination) throws SQLException {
        String query = "INSERT INTO destination (name, slug, country, description, image_name) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = getConnection();
             PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            pst.setString(1, destination.getName());
            pst.setString(2, generateSlug(destination.getName()));
            pst.setString(3, destination.getCountry());
            pst.setString(4, destination.getDescription());
            pst.setString(5, destination.getImageName());

            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                destination.setId(rs.getInt(1));
            }
        }
    }

    // ========== READ ALL ==========

    public List<Destination> getAll() throws SQLException {
        List<Destination> destinations = new ArrayList<>();
        String query = "SELECT * FROM destination ORDER BY id DESC";

        try (Connection connection = getConnection();
             Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                destinations.add(mapResultSetToDestination(rs));
            }
        }
        return destinations;
    }

    // ========== READ BY ID ==========

    public Destination getById(int id) throws SQLException {
        String query = "SELECT * FROM destination WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToDestination(rs);
                }
            }
        }
        return null;
    }

    // ========== UPDATE ==========

    public void update(Destination destination) throws SQLException {
        String query = "UPDATE destination SET name = ?, slug = ?, country = ?, description = ?, image_name = ? WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setString(1, destination.getName());
            pst.setString(2, generateSlug(destination.getName()));
            pst.setString(3, destination.getCountry());
            pst.setString(4, destination.getDescription());
            pst.setString(5, destination.getImageName());
            pst.setInt(6, destination.getId());

            pst.executeUpdate();
        }
    }

    // ========== DELETE ==========

    public void delete(int id) throws SQLException {
        String query = "DELETE FROM destination WHERE id = ?";

        try (Connection connection = getConnection();
             PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            pst.executeUpdate();
        }
    }

    // ========== HELPER METHODS ==========

    private Destination mapResultSetToDestination(ResultSet rs) throws SQLException {
        Destination destination = new Destination();
        destination.setId(rs.getInt("id"));
        destination.setName(rs.getString("name"));
        destination.setSlug(rs.getString("slug"));
        destination.setCountry(rs.getString("country"));
        destination.setDescription(rs.getString("description"));
        destination.setImageName(rs.getString("image_name"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            destination.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            destination.setUpdatedAt(updatedTs.toLocalDateTime());
        }

        return destination;
    }

    private String generateSlug(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .trim();
    }
}