package tn.esprit.services;

import tn.esprit.entities.Accommodation;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AccommodationService {

    // Removed cached connection to prevent "already closed" errors

    public void insert(Accommodation accommodation) throws SQLException {
        String query = "INSERT INTO accommodation (name, slug, type, address, price, image_name, latitude, longitude, destination_id) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            pst.setString(1, accommodation.getName());
            pst.setString(2, generateSlug(accommodation.getName()));
            pst.setString(3, accommodation.getType());
            pst.setString(4, accommodation.getAddress());
            pst.setBigDecimal(5, accommodation.getPrice());
            pst.setString(6, accommodation.getImageName());

            if (accommodation.getLatitude() != null) {
                pst.setDouble(7, accommodation.getLatitude());
            } else {
                pst.setNull(7, Types.DOUBLE);
            }

            if (accommodation.getLongitude() != null) {
                pst.setDouble(8, accommodation.getLongitude());
            } else {
                pst.setNull(8, Types.DOUBLE);
            }

            if (accommodation.getDestinationId() > 0) {
                pst.setInt(9, accommodation.getDestinationId());
            } else {
                pst.setNull(9, Types.INTEGER);
            }

            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                accommodation.setId(rs.getInt(1));
                System.out.println("✅ Accommodation inserted with ID: " + accommodation.getId());
            }
        }
    }

    public List<Accommodation> getAll() throws SQLException {
        List<Accommodation> accommodations = new ArrayList<>();
        String query = "SELECT a.*, d.name as destination_name FROM accommodation a " +
                "LEFT JOIN destination d ON a.destination_id = d.id ORDER BY a.id DESC";
        Connection connection = MyConnection.getInstance().getConnection();

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                accommodations.add(mapResultSetToAccommodation(rs));
            }
        }
        return accommodations;
    }

    public Accommodation getById(int id) throws SQLException {
        String query = "SELECT a.*, d.name as destination_name FROM accommodation a " +
                "LEFT JOIN destination d ON a.destination_id = d.id WHERE a.id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAccommodation(rs);
                }
            }
        }
        return null;
    }

    public List<Accommodation> getByDestination(int destinationId) throws SQLException {
        List<Accommodation> accommodations = new ArrayList<>();
        String query = "SELECT a.*, d.name as destination_name FROM accommodation a " +
                "LEFT JOIN destination d ON a.destination_id = d.id WHERE a.destination_id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, destinationId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    accommodations.add(mapResultSetToAccommodation(rs));
                }
            }
        }
        return accommodations;
    }

    public void update(Accommodation accommodation) throws SQLException {
        String query = "UPDATE accommodation SET name = ?, slug = ?, type = ?, address = ?, " +
                "price = ?, image_name = ?, latitude = ?, longitude = ?, destination_id = ? WHERE id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setString(1, accommodation.getName());
            pst.setString(2, generateSlug(accommodation.getName()));
            pst.setString(3, accommodation.getType());
            pst.setString(4, accommodation.getAddress());
            pst.setBigDecimal(5, accommodation.getPrice());
            pst.setString(6, accommodation.getImageName());

            if (accommodation.getLatitude() != null) {
                pst.setDouble(7, accommodation.getLatitude());
            } else {
                pst.setNull(7, Types.DOUBLE);
            }

            if (accommodation.getLongitude() != null) {
                pst.setDouble(8, accommodation.getLongitude());
            } else {
                pst.setNull(8, Types.DOUBLE);
            }

            if (accommodation.getDestinationId() > 0) {
                pst.setInt(9, accommodation.getDestinationId());
            } else {
                pst.setNull(9, Types.INTEGER);
            }

            pst.setInt(10, accommodation.getId());

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Accommodation updated: " + accommodation.getName());
            }
        }
    }

    public void delete(int id) throws SQLException {
        String query = "DELETE FROM accommodation WHERE id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Accommodation deleted with ID: " + id);
            }
        }
    }

    private Accommodation mapResultSetToAccommodation(ResultSet rs) throws SQLException {
        Accommodation accommodation = new Accommodation();
        accommodation.setId(rs.getInt("id"));
        accommodation.setName(rs.getString("name"));
        accommodation.setSlug(rs.getString("slug"));
        accommodation.setType(rs.getString("type"));
        accommodation.setAddress(rs.getString("address"));
        accommodation.setPrice(rs.getBigDecimal("price"));
        accommodation.setImageName(rs.getString("image_name"));

        double lat = rs.getDouble("latitude");
        if (!rs.wasNull()) accommodation.setLatitude(lat);

        double lng = rs.getDouble("longitude");
        if (!rs.wasNull()) accommodation.setLongitude(lng);

        int destId = rs.getInt("destination_id");
        if (!rs.wasNull()) accommodation.setDestinationId(destId);

        accommodation.setDestinationName(rs.getString("destination_name"));

        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            accommodation.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return accommodation;
    }

    private String generateSlug(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .trim();
    }
}