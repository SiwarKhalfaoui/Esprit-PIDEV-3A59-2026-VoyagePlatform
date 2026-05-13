package tn.esprit.services;

import tn.esprit.entities.Destination;
import tn.esprit.entities.Recommendation;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RecommendationService {

    private Connection connection;

    public RecommendationService() {
        connection = DatabaseConnection.getInstance().getConnection();
    }

    public List<Recommendation> getAll() {
        List<Recommendation> list = new ArrayList<>();

        String query = "SELECT r.*, d.name as dest_name, d.country as dest_country " +
                "FROM recommendation r " +
                "JOIN destination d ON r.destination_id = d.id";

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                Destination d = new Destination();
                d.setId(rs.getInt("destination_id"));
                d.setName(rs.getString("dest_name"));
                d.setCountry(rs.getString("dest_country"));

                Recommendation r = new Recommendation();
                r.setId(rs.getInt("id"));
                r.setDestination(d);
                r.setScore(rs.getDouble("score"));
                r.setReason(rs.getString("reason"));

                list.add(r);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load recommendations: " + e.getMessage(), e);
        }

        return list;
    }

    public void create(Recommendation recommendation) {
        String query = "INSERT INTO recommendation (destination_id, score, reason, created_at) VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, recommendation.getDestination().getId());
            ps.setDouble(2, recommendation.getScore());
            ps.setString(3, recommendation.getReason());
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create recommendation: " + e.getMessage(), e);
        }
    }

    public void delete(int recommendationId) {
        String query = "DELETE FROM recommendation WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, recommendationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete recommendation: " + e.getMessage(), e);
        }
    }

    public void update(Recommendation recommendation) {
        String query = "UPDATE recommendation SET destination_id = ?, score = ?, reason = ? WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, recommendation.getDestination().getId());
            ps.setDouble(2, recommendation.getScore());
            ps.setString(3, recommendation.getReason());
            ps.setInt(4, recommendation.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update recommendation: " + e.getMessage(), e);
        }
    }

    public List<Destination> getAllDestinations() {
        List<Destination> destinations = new ArrayList<>();
        String query = "SELECT id, name, country FROM destination ORDER BY name";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Destination destination = new Destination();
                destination.setId(rs.getInt("id"));
                destination.setName(rs.getString("name"));
                destination.setCountry(rs.getString("country"));
                destinations.add(destination);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load destinations: " + e.getMessage(), e);
        }

        return destinations;
    }

    public void adjustScore(int recommendationId, double delta) {
        String query = "UPDATE recommendation "
                + "SET score = GREATEST(0, LEAST(100, score + ?)) "
                + "WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setDouble(1, delta);
            ps.setInt(2, recommendationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update recommendation score: " + e.getMessage(), e);
        }
    }
}
