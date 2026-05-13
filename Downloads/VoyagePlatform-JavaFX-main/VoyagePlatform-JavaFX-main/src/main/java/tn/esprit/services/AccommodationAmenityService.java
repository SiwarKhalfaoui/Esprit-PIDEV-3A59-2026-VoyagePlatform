package tn.esprit.services;

import tn.esprit.entities.Amenity;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AccommodationAmenityService {

    // Removed cached connection and deleted initTable() to prevent H2 crashes

    public void addAmenityToAccommodation(int accommodationId, int amenityId) throws SQLException {
        String query = "INSERT IGNORE INTO accommodation_amenity (accommodation_id, amenity_id) VALUES (?, ?)";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);
            pst.setInt(2, amenityId);
            pst.executeUpdate();
        }
    }

    public void removeAmenityFromAccommodation(int accommodationId, int amenityId) throws SQLException {
        String query = "DELETE FROM accommodation_amenity WHERE accommodation_id = ? AND amenity_id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);
            pst.setInt(2, amenityId);
            pst.executeUpdate();
        }
    }

    public List<Amenity> getAmenitiesForAccommodation(int accommodationId) throws SQLException {
        List<Amenity> amenities = new ArrayList<>();
        String query = "SELECT a.* FROM amenity a " +
                "JOIN accommodation_amenity aa ON a.id = aa.amenity_id " +
                "WHERE aa.accommodation_id = ? ORDER BY a.name ASC";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Amenity amenity = new Amenity();
                    amenity.setId(rs.getInt("id"));
                    amenity.setName(rs.getString("name"));
                    amenities.add(amenity);
                }
            }
        }
        return amenities;
    }

    public void clearAmenitiesForAccommodation(int accommodationId) throws SQLException {
        String query = "DELETE FROM accommodation_amenity WHERE accommodation_id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, accommodationId);
            pst.executeUpdate();
        }
    }
}