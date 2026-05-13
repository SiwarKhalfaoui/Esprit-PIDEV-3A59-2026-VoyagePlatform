package tn.esprit.services;

import tn.esprit.entities.BookingTour;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.time.format.TextStyle;
import java.util.*;

public class BookingTourService {

    // ── All bookings for a guide ───────────────────────────────────────────

    public List<BookingTour> findByGuideId(int guideId) throws SQLException {
        List<BookingTour> list = new ArrayList<>();
        // pidev: no meeting_uuid column — it's meeting_link_expires_at in pidev
        // meetingUuid field is populated with meeting_link_expires_at as string (or left empty)
        String sql = """
                SELECT bt.id, bt.guide_id, bt.availability_id,
                       t.title AS tour_title,
                       bt.traveler_name, bt.traveler_email, bt.traveler_phone,
                       bt.number_of_people, bt.total_price,
                       bt.status, bt.meeting_link,
                       COALESCE(CAST(bt.meeting_link_expires_at AS CHAR), '') AS meeting_uuid,
                       bt.created_at
                FROM booking_tour bt
                LEFT JOIN tour t ON bt.tour_id = t.id
                WHERE bt.guide_id = ?
                ORDER BY bt.created_at DESC
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<BookingTour> findAll() throws SQLException {
        List<BookingTour> list = new ArrayList<>();
        // pidev: no meeting_uuid column
        String sql = """
                SELECT bt.id, bt.guide_id, bt.availability_id,
                       t.title AS tour_title,
                       bt.traveler_name, bt.traveler_email, bt.traveler_phone,
                       bt.number_of_people, bt.total_price,
                       bt.status, bt.meeting_link,
                       COALESCE(CAST(bt.meeting_link_expires_at AS CHAR), '') AS meeting_uuid,
                       bt.created_at
                FROM booking_tour bt
                LEFT JOIN tour t ON bt.tour_id = t.id
                ORDER BY bt.created_at DESC
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public void createBooking(int guideId, int tourId, Integer availabilityId, String name, String email, String phone, int people, double total) throws SQLException {
        // pidev: status NOT NULL, total_price is decimal, no meeting_uuid
        String sql = """
                INSERT INTO booking_tour (guide_id, tour_id, availability_id, traveler_name, traveler_email, traveler_phone, number_of_people, total_price, status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'pending', NOW())
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            ps.setInt(2, tourId);
            if (availabilityId != null) {
                ps.setInt(3, availabilityId);
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, name);
            ps.setString(5, email);
            ps.setString(6, phone);
            ps.setInt   (7, people);
            ps.setDouble(8, total); // pidev stores as decimal — JDBC setDouble is compatible
            ps.executeUpdate();
        }
    }

    public void save(BookingTour booking, int tourId) throws SQLException {
        // pidev: no meeting_uuid column — we write meeting_link only
        String sql = """
                INSERT INTO booking_tour (guide_id, tour_id, availability_id, traveler_name, traveler_email, traveler_phone,
                                         number_of_people, total_price, status, meeting_link, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt   (1,  booking.getGuideId());
            ps.setInt   (2,  tourId);
            if (booking.getAvailabilityId() != null) {
                ps.setInt(3, booking.getAvailabilityId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4,  booking.getTravelerName());
            ps.setString(5,  booking.getTravelerEmail());
            ps.setString(6,  booking.getTravelerPhone());
            ps.setInt   (7,  booking.getNumberOfPeople());
            ps.setDouble(8,  booking.getTotalPrice());
            ps.setString(9,  booking.getStatus());
            ps.setString(10, booking.getMeetingLink());
            // pidev: created_at is NOT NULL
            ps.setTimestamp(11, booking.getCreatedAt() != null
                    ? Timestamp.valueOf(booking.getCreatedAt())
                    : new Timestamp(System.currentTimeMillis()));
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) booking.setId(rs.getInt(1));
            }
        }
    }

    public void updateMeetingLink(int bookingId, String link, String uuid) throws SQLException {
        // pidev: no meeting_uuid column — only update meeting_link
        String sql = "UPDATE booking_tour SET meeting_link = ? WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, link);
            ps.setInt   (2, bookingId);
            ps.executeUpdate();
        }
    }

    // ── Update booking status ──────────────────────────────────────────────

    public void updateStatus(int bookingId, String newStatus) throws SQLException {
        String sql = "UPDATE booking_tour SET status = ? WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt   (2, bookingId);
            ps.executeUpdate();
        }
    }

    // ── Dashboard stat cards ───────────────────────────────────────────────

    public int countUpcoming(int guideId) throws SQLException {
        return countByStatus(guideId, "pending");
    }

    public double revenueThisMonth(int guideId) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(total_price), 0)
                FROM booking_tour
                WHERE guide_id = ?
                  AND status = 'confirmed'
                  AND MONTH(created_at) = MONTH(NOW())
                  AND YEAR(created_at)  = YEAR(NOW())
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }

    public int countUnreadMessages(int guideId) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM message_tour mt
                JOIN booking_tour bt ON mt.booking_tour_id = bt.id
                WHERE bt.guide_id = ?
                  AND mt.sender_type = 'traveler'
                  AND mt.is_read = false
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int countTotalConfirmed(int guideId) throws SQLException {
        return countByStatus(guideId, "confirmed");
    }

    public int countTotal(int guideId) throws SQLException {
        return countByStatus(guideId, null);
    }

    public int countPending(int guideId) throws SQLException {
        return countByStatus(guideId, "pending");
    }

    public int countConfirmed(int guideId) throws SQLException {
        return countByStatus(guideId, "confirmed");
    }

    public int countCancelled(int guideId) throws SQLException {
        return countByStatus(guideId, "cancelled");
    }

    public double totalRevenue(int guideId) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(total_price), 0)
                FROM booking_tour
                WHERE guide_id = ? AND status = 'confirmed'
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }

    // ── Monthly bookings chart (last 6 months) ─────────────────────────────

    public LinkedHashMap<String, Integer> monthlyBookings(int guideId) throws SQLException {
        LinkedHashMap<String, Integer> result = new LinkedHashMap<>();

        java.time.LocalDate now = java.time.LocalDate.now();
        for (int i = 5; i >= 0; i--) {
            java.time.LocalDate m = now.minusMonths(i);
            String key = m.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                    + " " + m.getYear();
            result.put(key, 0);
        }

        String sql = """
                SELECT DATE_FORMAT(created_at, '%b %Y') AS month_label,
                       COUNT(*) AS cnt
                FROM booking_tour
                WHERE guide_id = ?
                  AND created_at >= DATE_SUB(NOW(), INTERVAL 6 MONTH)
                GROUP BY month_label
                ORDER BY MIN(created_at)
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String label = rs.getString("month_label");
                    int    count = rs.getInt   ("cnt");
                    result.replaceAll((k, v) -> k.equals(label) ? count : v);
                }
            }
        }
        return result;
    }

    // ── AI Smart Suggestions ───────────────────────────────────────────────

    public String getMostViewedTourTitle(int guideId) throws SQLException {
        String sql = """
                SELECT t.title, COUNT(tv.id) AS view_count
                FROM tour t
                LEFT JOIN tour_view tv ON tv.tour_id = t.id
                WHERE t.guide_id = ?
                GROUP BY t.id, t.title
                ORDER BY view_count DESC
                LIMIT 1
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("title") + " (" + rs.getInt("view_count") + " views)";
            }
        }
        return null;
    }

    public String getPeakMonth(int guideId) throws SQLException {
        String sql = """
                SELECT MONTHNAME(created_at) AS mname, COUNT(*) AS cnt
                FROM booking_tour
                WHERE guide_id = ?
                GROUP BY mname
                ORDER BY cnt DESC
                LIMIT 1
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("mname");
            }
        }
        return null;
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private int countByStatus(int guideId, String status) throws SQLException {
        String sql = status == null
                ? "SELECT COUNT(*) FROM booking_tour WHERE guide_id = ?"
                : "SELECT COUNT(*) FROM booking_tour WHERE guide_id = ? AND status = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            if (status != null) ps.setString(2, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public java.util.Map<java.time.LocalDate, Integer> getDailyBookingsLast30Days(int guideId) throws SQLException {
        java.util.Map<java.time.LocalDate, Integer> result = new java.util.TreeMap<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 0; i < 30; i++) {
            result.put(today.minusDays(i), 0);
        }

        String query = """
                SELECT DATE(created_at) as b_date, COUNT(*) as cnt
                FROM booking_tour
                WHERE guide_id = ? AND created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)
                GROUP BY b_date
                """;
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(query)) {
            ps.setInt(1, guideId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getDate("b_date").toLocalDate(), rs.getInt("cnt"));
                }
            }
        }
        return result;
    }

    public double getAverageBookingValue(int guideId) throws SQLException {
        String query = "SELECT AVG(total_price) FROM booking_tour WHERE guide_id = ? AND status = 'confirmed'";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(query)) {
            ps.setInt(1, guideId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0.0;
            }
        }
    }

    public java.util.Map<String, Integer> getStatusDistribution(int guideId) throws SQLException {
        java.util.Map<String, Integer> result = new java.util.HashMap<>();
        String query = "SELECT status, COUNT(*) as cnt FROM booking_tour WHERE guide_id = ? GROUP BY status";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(query)) {
            ps.setInt(1, guideId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString("status"), rs.getInt("cnt"));
                }
            }
        }
        return result;
    }

    private BookingTour mapRow(ResultSet rs) throws SQLException {
        BookingTour b = new BookingTour();
        b.setId            (rs.getInt   ("id"));
        b.setGuideId       (rs.getInt   ("guide_id"));

        int availabilityId = rs.getInt("availability_id");
        if (!rs.wasNull()) {
            b.setAvailabilityId(availabilityId);
        }

        b.setTourTitle     (rs.getString("tour_title"));
        b.setTravelerName  (rs.getString("traveler_name"));
        b.setTravelerEmail (rs.getString("traveler_email"));
        b.setTravelerPhone (rs.getString("traveler_phone"));
        b.setNumberOfPeople(rs.getInt   ("number_of_people"));
        b.setTotalPrice    (rs.getDouble("total_price")); // pidev decimal → Java double
        b.setStatus        (rs.getString("status"));
        b.setMeetingLink   (rs.getString("meeting_link"));
        // pidev has no meeting_uuid — we aliased meeting_link_expires_at as meeting_uuid
        try { b.setMeetingUuid(rs.getString("meeting_uuid")); }
        catch (SQLException ignored) { /* column missing — skip gracefully */ }
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) b.setCreatedAt(ts.toLocalDateTime());
        return b;
    }
}