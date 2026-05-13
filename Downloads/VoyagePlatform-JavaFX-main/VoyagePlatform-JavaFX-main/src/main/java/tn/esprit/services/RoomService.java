package tn.esprit.services;

import tn.esprit.entities.Room;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoomService {

    private Connection connection;

    public RoomService() {
        this.connection = MyConnection.getInstance().getConnection();
    }

    // ========== CREATE ==========

    public void insert(Room room) throws SQLException {
        String query = "INSERT INTO room (room_number, capacity, price, is_available, accommodation_id) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            pst.setInt(1, room.getRoomNumber());
            pst.setInt(2, room.getCapacity());
            pst.setBigDecimal(3, room.getPrice());
            pst.setBoolean(4, room.isAvailable());
            pst.setInt(5, room.getAccommodationId());

            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                room.setId(rs.getInt(1));
                System.out.println("✅ Room inserted with ID: " + room.getId());
                updateAccommodationPrice(room.getAccommodationId());
            }
        }
    }

    // ========== READ ALL ==========

    public List<Room> getAll() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String query = "SELECT r.*, a.name as accommodation_name FROM room r " +
                "LEFT JOIN accommodation a ON r.accommodation_id = a.id " +
                "ORDER BY r.id DESC";

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            while (rs.next()) {
                rooms.add(mapResultSetToRoom(rs));
            }
        }

        return rooms;
    }

    // ========== READ BY ID ==========

    public Room getById(int id) throws SQLException {
        String query = "SELECT r.*, a.name as accommodation_name FROM room r " +
                "LEFT JOIN accommodation a ON r.accommodation_id = a.id " +
                "WHERE r.id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToRoom(rs);
                }
            }
        }

        return null;
    }

    // ========== READ BY ACCOMMODATION ==========

    public List<Room> getByAccommodation(int accommodationId) throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String query = "SELECT r.*, a.name as accommodation_name FROM room r " +
                "LEFT JOIN accommodation a ON r.accommodation_id = a.id " +
                "WHERE r.accommodation_id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    rooms.add(mapResultSetToRoom(rs));
                }
            }
        }

        return rooms;
    }

    // ========== GET AVAILABLE ROOMS ==========

    public List<Room> getAvailableRooms() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String query = "SELECT r.*, a.name as accommodation_name FROM room r " +
                "LEFT JOIN accommodation a ON r.accommodation_id = a.id " +
                "WHERE r.is_available = TRUE";

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            while (rs.next()) {
                rooms.add(mapResultSetToRoom(rs));
            }
        }

        return rooms;
    }

    // ========== UPDATE ==========

    public void update(Room room) throws SQLException {
        String query = "UPDATE room SET room_number = ?, capacity = ?, price = ?, " +
                "is_available = ?, accommodation_id = ? WHERE id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, room.getRoomNumber());
            pst.setInt(2, room.getCapacity());
            pst.setBigDecimal(3, room.getPrice());
            pst.setBoolean(4, room.isAvailable());
            pst.setInt(5, room.getAccommodationId());
            pst.setInt(6, room.getId());

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Room updated with ID: " + room.getId());
                updateAccommodationPrice(room.getAccommodationId());
            } else {
                System.out.println("❌ Room not found with ID: " + room.getId());
            }
        }
    }

    // ========== DELETE ==========

    public void delete(int id) throws SQLException {
        Room room = getById(id);
        if (room == null) return;
        int accId = room.getAccommodationId();

        String query = "DELETE FROM room WHERE id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Room deleted with ID: " + id);
                updateAccommodationPrice(accId);
            } else {
                System.out.println("❌ Room not found with ID: " + id);
            }
        }
    }

    // ========== HELPER METHODS ==========

    private Room mapResultSetToRoom(ResultSet rs) throws SQLException {
        Room room = new Room();
        room.setId(rs.getInt("id"));
        room.setRoomNumber(rs.getInt("room_number"));
        room.setCapacity(rs.getInt("capacity"));
        room.setPrice(rs.getBigDecimal("price"));
        room.setAvailable(rs.getBoolean("is_available"));
        room.setAccommodationId(rs.getInt("accommodation_id"));
        room.setAccommodationName(rs.getString("accommodation_name"));
        return room;
    }

    private void updateAccommodationPrice(int accommodationId) throws SQLException {
        String query = "SELECT MIN(price) AS min_price FROM room WHERE accommodation_id = ?";
        java.math.BigDecimal minPrice = java.math.BigDecimal.ZERO;
        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    minPrice = rs.getBigDecimal("min_price");
                    if (minPrice == null) minPrice = java.math.BigDecimal.ZERO;
                }
            }
        }

        String updateQuery = "UPDATE accommodation SET price = ? WHERE id = ?";
        try (PreparedStatement pst = connection.prepareStatement(updateQuery)) {
            pst.setBigDecimal(1, minPrice);
            pst.setInt(2, accommodationId);
            pst.executeUpdate();
        }
    }
}