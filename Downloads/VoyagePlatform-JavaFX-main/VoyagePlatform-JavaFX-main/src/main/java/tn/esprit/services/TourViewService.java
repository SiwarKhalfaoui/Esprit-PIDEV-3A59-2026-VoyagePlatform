package tn.esprit.services;

import tn.esprit.entities.TourView;
import tn.esprit.utils.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class TourViewService {

    private final Connection connection;

    public TourViewService() {
        this.connection = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Adds a new view record for the specified tour.
     * pidev tour_view: viewed_at is NOT NULL, ip_address and session_id exist but are nullable.
     * JavaFX doesn't track IP/session so we pass NULL for those.
     */
    public void trackView(int tourId) throws SQLException {
        // pidev: viewed_at NOT NULL — use NOW() to satisfy constraint
        // ip_address and session_id are nullable in pidev — JavaFX passes NULL
        String query = "INSERT INTO tour_view (tour_id, viewed_at, ip_address, session_id) VALUES (?, NOW(), NULL, NULL)";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, tourId);
            stmt.executeUpdate();
        }
    }

    public int getTotalViewsForGuide(int guideId) throws SQLException {
        String query = "SELECT COUNT(*) FROM tour_view v JOIN tour t ON v.tour_id = t.id WHERE t.guide_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, guideId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public java.util.Map<java.time.LocalDate, Integer> getDailyViewsLast30Days(int guideId) throws SQLException {
        java.util.Map<java.time.LocalDate, Integer> result = new java.util.TreeMap<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 0; i < 30; i++) {
            result.put(today.minusDays(i), 0);
        }

        String query = """
                SELECT DATE(v.viewed_at) as view_date, COUNT(*) as cnt
                FROM tour_view v
                JOIN tour t ON v.tour_id = t.id
                WHERE t.guide_id = ? AND v.viewed_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)
                GROUP BY view_date
                """;
        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setInt(1, guideId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getDate("view_date").toLocalDate(), rs.getInt("cnt"));
                }
            }
        }
        return result;
    }
}