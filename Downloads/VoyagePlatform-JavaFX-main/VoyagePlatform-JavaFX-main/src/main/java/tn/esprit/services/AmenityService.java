package tn.esprit.services;

import tn.esprit.entities.Amenity;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AmenityService {

    // Removed the cached connection from constructor to prevent "already closed" errors

    public void insert(Amenity amenity) throws SQLException {
        String query = "INSERT INTO amenity (name) VALUES (?)";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            pst.setString(1, amenity.getName());
            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                amenity.setId(rs.getInt(1));
                System.out.println("✅ Amenity inserted with ID: " + amenity.getId());
            }
        }
    }

    public List<Amenity> getAll() throws SQLException {
        List<Amenity> amenities = new ArrayList<>();
        String query = "SELECT * FROM amenity ORDER BY name ASC";
        Connection connection = MyConnection.getInstance().getConnection();

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) {
                amenities.add(mapResultSetToAmenity(rs));
            }
        }
        return amenities;
    }

    public Amenity getById(int id) throws SQLException {
        String query = "SELECT * FROM amenity WHERE id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToAmenity(rs);
                }
            }
        }
        return null;
    }

    public void update(Amenity amenity) throws SQLException {
        String query = "UPDATE amenity SET name = ? WHERE id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setString(1, amenity.getName());
            pst.setInt(2, amenity.getId());
            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Amenity updated: " + amenity.getName());
            }
        }
    }

    public void delete(int id) throws SQLException {
        String query = "DELETE FROM amenity WHERE id = ?";
        Connection connection = MyConnection.getInstance().getConnection();

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);
            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Amenity deleted with ID: " + id);
            }
        }
    }

    private Amenity mapResultSetToAmenity(ResultSet rs) throws SQLException {
        Amenity amenity = new Amenity();
        amenity.setId(rs.getInt("id"));
        amenity.setName(rs.getString("name"));
        return amenity;
    }
}