package tn.esprit.services;

import tn.esprit.entities.AccommodationReservation;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AccommodationReservationService {

    public AccommodationReservationService() {}

    // ========== CREATE ==========
    public void insert(AccommodationReservation reservation) throws SQLException {
        String query = "INSERT INTO accommodation_reservation " +
                "(reservation_code, user_id, room_id, check_in_date, check_out_date, " +
                "total_price, final_price, status, payment_method, voucher_code_id, " +
                "number_of_guests, guest_phone, special_requests) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {

            if (reservation.getReservationCode() == null || reservation.getReservationCode().isEmpty()) {
                reservation.setReservationCode(generateReservationCode());
            }

            pst.setString(1, reservation.getReservationCode());
            pst.setInt(2, reservation.getUserId());
            pst.setInt(3, reservation.getRoomId());

            if (reservation.getCheckInDate() != null) {
                pst.setDate(4, java.sql.Date.valueOf(reservation.getCheckInDate()));
            } else {
                pst.setNull(4, Types.DATE);
            }

            if (reservation.getCheckOutDate() != null) {
                pst.setDate(5, java.sql.Date.valueOf(reservation.getCheckOutDate()));
            } else {
                pst.setNull(5, Types.DATE);
            }

            pst.setBigDecimal(6, reservation.getTotalPrice());
            pst.setBigDecimal(7, reservation.getFinalPrice());
            pst.setString(8, reservation.getStatus());
            pst.setString(9, reservation.getPaymentMethod());

            if (reservation.getVoucherCodeId() != null) {
                pst.setInt(10, reservation.getVoucherCodeId());
            } else {
                pst.setNull(10, Types.INTEGER);
            }

            pst.setInt(11, reservation.getNumberOfGuests());
            pst.setString(12, reservation.getGuestPhone());
            pst.setString(13, reservation.getSpecialRequests());

            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                reservation.setId(rs.getInt(1));
                System.out.println("✅ Reservation inserted with ID: " + reservation.getId());
            }
        }
    }

    // ========== READ ALL ==========
    public List<AccommodationReservation> getAll() throws SQLException {
        List<AccommodationReservation> reservations = new ArrayList<>();

        String query = "SELECT ar.*, u.email as user_name, r.room_number " +
                "FROM accommodation_reservation ar " +
                "LEFT JOIN users u ON ar.user_id = u.id " +
                "LEFT JOIN room r ON ar.room_id = r.id " +
                "ORDER BY ar.id DESC";

        Connection connection = MyConnection.getInstance().getConnection();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                reservations.add(mapResultSetToReservation(rs));
            }
        }
        return reservations;
    }

    // ========== READ BY ID ==========
    public AccommodationReservation getById(int id) throws SQLException {
        String query = "SELECT ar.*, u.email as user_name, r.room_number " +
                "FROM accommodation_reservation ar " +
                "LEFT JOIN users u ON ar.user_id = u.id " +
                "LEFT JOIN room r ON ar.room_id = r.id " +
                "WHERE ar.id = ?";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToReservation(rs);
                }
            }
        }
        return null;
    }

    // ========== READ BY USER ==========
    public List<AccommodationReservation> getByUser(int userId) throws SQLException {
        List<AccommodationReservation> reservations = new ArrayList<>();
        String query = "SELECT ar.*, u.email as user_name, r.room_number " +
                "FROM accommodation_reservation ar " +
                "LEFT JOIN users u ON ar.user_id = u.id " +
                "LEFT JOIN room r ON ar.room_id = r.id " +
                "WHERE ar.user_id = ? " +
                "ORDER BY ar.check_in_date DESC";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, userId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    reservations.add(mapResultSetToReservation(rs));
                }
            }
        }
        return reservations;
    }

    // ========== CHECK AVAILABILITY ==========
    public boolean isRoomAvailable(int roomId, LocalDate checkIn, LocalDate checkOut) throws SQLException {
        return isRoomAvailable(roomId, checkIn, checkOut, -1);
    }

    public boolean isRoomAvailable(int roomId, LocalDate checkIn, LocalDate checkOut, int excludeReservationId) throws SQLException {
        String query = "SELECT COUNT(*) as count FROM accommodation_reservation " +
                "WHERE room_id = ? AND status != 'cancelled' " +
                "AND check_in_date < ? AND check_out_date > ? " +
                "AND id != ?";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, roomId);
            pst.setDate(2, java.sql.Date.valueOf(checkOut));
            pst.setDate(3, java.sql.Date.valueOf(checkIn));
            pst.setInt(4, excludeReservationId);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("count") == 0;
                }
            }
        }
        return false;
    }

    // ========== UPDATE ==========
    public void update(AccommodationReservation reservation) throws SQLException {
        String query = "UPDATE accommodation_reservation SET " +
                "user_id = ?, room_id = ?, check_in_date = ?, check_out_date = ?, " +
                "total_price = ?, final_price = ?, status = ?, payment_method = ?, " +
                "voucher_code_id = ?, number_of_guests = ?, guest_phone = ?, special_requests = ? " +
                "WHERE id = ?";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, reservation.getUserId());
            pst.setInt(2, reservation.getRoomId());

            if (reservation.getCheckInDate() != null) {
                pst.setDate(3, java.sql.Date.valueOf(reservation.getCheckInDate()));
            } else {
                pst.setNull(3, Types.DATE);
            }

            if (reservation.getCheckOutDate() != null) {
                pst.setDate(4, java.sql.Date.valueOf(reservation.getCheckOutDate()));
            } else {
                pst.setNull(4, Types.DATE);
            }

            pst.setBigDecimal(5, reservation.getTotalPrice());
            pst.setBigDecimal(6, reservation.getFinalPrice());
            pst.setString(7, reservation.getStatus());
            pst.setString(8, reservation.getPaymentMethod());

            if (reservation.getVoucherCodeId() != null) {
                pst.setInt(9, reservation.getVoucherCodeId());
            } else {
                pst.setNull(9, Types.INTEGER);
            }

            pst.setInt(10, reservation.getNumberOfGuests());
            pst.setString(11, reservation.getGuestPhone());
            pst.setString(12, reservation.getSpecialRequests());
            pst.setInt(13, reservation.getId());

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Reservation updated with ID: " + reservation.getId());
            } else {
                System.out.println("❌ Reservation not found with ID: " + reservation.getId());
            }
        }
    }

    // ========== DELETE ==========
    public void delete(int id) throws SQLException {
        String query = "DELETE FROM accommodation_reservation WHERE id = ?";

        Connection connection = MyConnection.getInstance().getConnection();
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Reservation deleted with ID: " + id);
            } else {
                System.out.println("❌ Reservation not found with ID: " + id);
            }
        }
    }

    // ========== HELPER ==========
    private AccommodationReservation mapResultSetToReservation(ResultSet rs) throws SQLException {
        AccommodationReservation reservation = new AccommodationReservation();
        reservation.setId(rs.getInt("id"));

        try { reservation.setReservationCode(rs.getString("reservation_code")); } catch (SQLException ignored) {}

        reservation.setUserId(rs.getInt("user_id"));
        reservation.setRoomId(rs.getInt("room_id"));

        Date checkIn = rs.getDate("check_in_date");
        if (checkIn != null) reservation.setCheckInDate(checkIn.toLocalDate());

        Date checkOut = rs.getDate("check_out_date");
        if (checkOut != null) reservation.setCheckOutDate(checkOut.toLocalDate());

        try { reservation.setTotalPrice(rs.getBigDecimal("total_price")); } catch (SQLException ignored) {}
        try { reservation.setFinalPrice(rs.getBigDecimal("final_price")); } catch (SQLException ignored) {}

        reservation.setStatus(rs.getString("status"));

        try { reservation.setPaymentMethod(rs.getString("payment_method")); } catch (SQLException ignored) {}

        try {
            int voucherId = rs.getInt("voucher_code_id");
            if (!rs.wasNull()) reservation.setVoucherCodeId(voucherId);
        } catch (SQLException ignored) {}

        try { reservation.setNumberOfGuests(rs.getInt("number_of_guests")); } catch (SQLException ignored) {}
        try { reservation.setGuestPhone(rs.getString("guest_phone")); } catch (SQLException ignored) {}
        try { reservation.setSpecialRequests(rs.getString("special_requests")); } catch (SQLException ignored) {}

        reservation.setUserName(rs.getString("user_name"));

        try {
            String roomNum = rs.getString("room_number");
            if (roomNum != null) reservation.setRoomNumber(roomNum);
        } catch (SQLException ignored) {}

        try {
            Timestamp createdTs = rs.getTimestamp("created_at");
            if (createdTs != null) reservation.setCreatedAt(createdTs.toLocalDateTime());
        } catch (SQLException ignored) {}

        try {
            Timestamp updatedTs = rs.getTimestamp("updated_at");
            if (updatedTs != null) reservation.setUpdatedAt(updatedTs.toLocalDateTime());
        } catch (SQLException ignored) {}

        return reservation;
    }

    private String generateReservationCode() {
        return "RES-" + java.time.Year.now().getValue() + "-" +
                java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}