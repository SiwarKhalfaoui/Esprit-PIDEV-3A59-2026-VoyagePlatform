package tn.esprit.services;

import tn.esprit.entities.RecommendationFeedback;
import tn.esprit.utils.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RecommendationFeedbackService {

    private final Connection connection;

    public RecommendationFeedbackService() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    public void create(RecommendationFeedback feedback) {
        String query = "INSERT INTO recommendation_feedback "
                + "(liked, comment, approved, moderation_reason, created_at, recommendation_id, user_id) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setBoolean(1, feedback.isLiked());
            ps.setString(2, feedback.getComment());
            ps.setBoolean(3, feedback.isApproved());
            ps.setString(4, feedback.getModerationReason());
            ps.setTimestamp(5, Timestamp.valueOf(
                    feedback.getCreatedAt() == null ? LocalDateTime.now() : feedback.getCreatedAt()));
            ps.setInt(6, feedback.getRecommendationId());

            if (feedback.getUserId() == null) {
                ps.setNull(7, java.sql.Types.INTEGER);
            } else {
                ps.setInt(7, feedback.getUserId());
            }

            ps.executeUpdate();
        } catch (SQLException e) {
            String message = "Failed to create recommendation feedback: " + e.getMessage();
            if (e.getErrorCode() == 1452) { // MySQL Foreign Key constraint fails
                message = "Failed to create feedback: The User ID provided does not exist in the 'user' table. Please ensure at least one user exists in the database.";
            } else if (e.getErrorCode() == 1048) { // MySQL Column cannot be null
                message = "Failed to create feedback: User ID is required by the database and cannot be null. Please ensure at least one user exists in the 'user' table.";
            }
            throw new RuntimeException(message, e);
        }
    }

    public Integer getFirstUserId() {
        String query = "SELECT id FROM user LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            System.err.println("Failed to fetch any user ID: " + e.getMessage());
        }
        return null;
    }

    public Optional<Boolean> getLatestReaction(int recommendationId, Integer userId) {
        if (userId == null) {
            return Optional.empty();
        }
        String query = "SELECT liked FROM recommendation_feedback "
                + "WHERE recommendation_id = ? AND user_id = ? "
                + "ORDER BY created_at DESC, id DESC LIMIT 1";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, recommendationId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getBoolean("liked"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load feedback reaction: " + e.getMessage(), e);
        }

        return Optional.empty();
    }

    public List<RecommendationFeedback> getAll() {
        List<RecommendationFeedback> feedbacks = new ArrayList<>();
        String query = "SELECT id, liked, comment, approved, moderation_reason, created_at, recommendation_id, user_id "
                + "FROM recommendation_feedback ORDER BY created_at DESC, id DESC";

        try (PreparedStatement ps = connection.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RecommendationFeedback feedback = new RecommendationFeedback();
                feedback.setId(rs.getInt("id"));
                feedback.setLiked(rs.getBoolean("liked"));
                feedback.setComment(rs.getString("comment"));
                feedback.setApproved(rs.getBoolean("approved"));
                feedback.setModerationReason(rs.getString("moderation_reason"));

                Timestamp createdAt = rs.getTimestamp("created_at");
                if (createdAt != null) {
                    feedback.setCreatedAt(createdAt.toLocalDateTime());
                }

                feedback.setRecommendationId(rs.getInt("recommendation_id"));
                feedback.setUserId(rs.getInt("user_id"));
                feedbacks.add(feedback);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load recommendation feedbacks: " + e.getMessage(), e);
        }

        return feedbacks;
    }

    public void delete(int feedbackId) {
        String query = "DELETE FROM recommendation_feedback WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, feedbackId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete recommendation feedback: " + e.getMessage(), e);
        }
    }

    /**
     * Calculates the score based on likes and dislikes.
     * Likes = +10, Dislikes = -10, centered around 50.
     * Score = 50 + (likes * 10) - (dislikes * 10), clamped between 0 and 100.
     */
    public double getCalculatedScore(int recommendationId) {
        String query = "SELECT " +
                "SUM(CASE WHEN liked = 1 THEN 1 ELSE 0 END) as likes, " +
                "SUM(CASE WHEN liked = 0 THEN 1 ELSE 0 END) as dislikes " +
                "FROM recommendation_feedback WHERE recommendation_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, recommendationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int likes = rs.getInt("likes");
                    int dislikes = rs.getInt("dislikes");
                    double score = 50.0 + (likes * 10.0) - (dislikes * 10.0);
                    return Math.max(0.0, Math.min(100.0, score));
                }
            }
        } catch (SQLException e) {
            System.err.println("Failed to calculate score for recommendation " + recommendationId + ": " + e.getMessage());
        }
        return 50.0; // Default score if no feedback or error
    }
}
