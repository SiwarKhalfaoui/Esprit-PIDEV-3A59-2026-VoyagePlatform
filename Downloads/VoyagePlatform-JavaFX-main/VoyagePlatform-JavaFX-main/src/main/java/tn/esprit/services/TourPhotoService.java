package tn.esprit.services;

import tn.esprit.entities.TourPhoto;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TourPhotoService {

    public void add(TourPhoto photo) throws SQLException {
        // pidev column: image (not image_path), caption exists
        String sql = "INSERT INTO tour_photo (tour_id, image, caption) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt   (1, photo.getTourId());
            ps.setString(2, photo.getImagePath()); // imagePath field → pidev column: image
            ps.setString(3, "");                   // caption: pidev has it, JavaFX leaves empty
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) photo.setId(keys.getInt(1));
            }
        }
    }

    public void addAll(int tourId, List<String> paths) throws SQLException {
        // pidev column: image (not image_path)
        String sql = "INSERT INTO tour_photo (tour_id, image, caption) VALUES (?, ?, ?)";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            for (String path : paths) {
                ps.setInt   (1, tourId);
                ps.setString(2, path); // → pidev column: image
                ps.setString(3, "");   // caption: pidev has it, JavaFX leaves empty
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<TourPhoto> findByTourId(int tourId) throws SQLException {
        List<TourPhoto> list = new ArrayList<>();
        String sql = "SELECT * FROM tour_photo WHERE tour_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            ps.setInt(1, tourId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TourPhoto(
                            rs.getInt   ("id"),
                            rs.getInt   ("tour_id"),
                            rs.getString("image"), // pidev column: image → imagePath field
                            false,                 // isCover: not in pidev, default false
                            0));                   // sortOrder: not in pidev, default 0
                }
            }
        }
        return list;
    }

    public void delete(int photoId) throws SQLException {
        String sql = "DELETE FROM tour_photo WHERE id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            ps.setInt(1, photoId);
            ps.executeUpdate();
        }
    }

    public void deleteAllForTour(int tourId) throws SQLException {
        String sql = "DELETE FROM tour_photo WHERE tour_id = ?";
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(sql)) {
            ps.setInt(1, tourId);
            ps.executeUpdate();
        }
    }
}