package tn.esprit.services;

import tn.esprit.entities.GuideAvailability;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GuideAvailabilityService {

    private Connection connection;

    public GuideAvailabilityService() {
        connection = DatabaseConnection.getInstance().getConnection();
    }

    public void add(GuideAvailability availability) {
        String query = "INSERT INTO guide_availability (guide_id, date, start_time, end_time, max_people, is_available) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, availability.getGuideId());
            stmt.setDate(2, Date.valueOf(availability.getDate()));
            stmt.setTime(3, Time.valueOf(availability.getStartTime()));
            stmt.setTime(4, Time.valueOf(availability.getEndTime()));
            stmt.setInt(5, availability.getMaxPeople());
            stmt.setBoolean(6, availability.isAvailable());
            stmt.executeUpdate();
            
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    availability.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void delete(int id) {
        String query = "DELETE FROM guide_availability WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void update(GuideAvailability availability) {
        String query = "UPDATE guide_availability SET guide_id = ?, date = ?, start_time = ?, end_time = ?, max_people = ?, is_available = ? WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, availability.getGuideId());
            stmt.setDate(2, Date.valueOf(availability.getDate()));
            stmt.setTime(3, Time.valueOf(availability.getStartTime()));
            stmt.setTime(4, Time.valueOf(availability.getEndTime()));
            stmt.setInt(5, availability.getMaxPeople());
            stmt.setBoolean(6, availability.isAvailable());
            stmt.setInt(7, availability.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<GuideAvailability> getAvailabilitiesByGuide(int guideId) {
        List<GuideAvailability> list = new ArrayList<>();
        // Query also calculates bookedPeople by joining with booking_tour
        String query = "SELECT a.*, " +
                       "(SELECT COALESCE(SUM(b.number_of_people), 0) FROM booking_tour b WHERE b.availability_id = a.id AND b.status != 'cancelled') as booked_people " +
                       "FROM guide_availability a WHERE a.guide_id = ? ORDER BY a.date ASC, a.start_time ASC";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, guideId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                GuideAvailability a = new GuideAvailability();
                a.setId(rs.getInt("id"));
                a.setGuideId(rs.getInt("guide_id"));
                a.setDate(rs.getDate("date").toLocalDate());
                a.setStartTime(rs.getTime("start_time").toLocalTime());
                a.setEndTime(rs.getTime("end_time").toLocalTime());
                a.setMaxPeople(rs.getInt("max_people"));
                a.setAvailable(rs.getBoolean("is_available"));
                a.setBookedPeople(rs.getInt("booked_people"));
                list.add(a);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<GuideAvailability> getAvailableSlots(java.time.LocalDate date, java.time.LocalTime startTime, java.time.LocalTime endTime) {
        List<GuideAvailability> list = new ArrayList<>();
        String query = "SELECT a.*, " +
                       "(SELECT COALESCE(SUM(b.number_of_people), 0) FROM booking_tour b WHERE b.availability_id = a.id AND b.status != 'cancelled') as booked_people " +
                       "FROM guide_availability a WHERE a.date = ? AND a.start_time <= ? AND a.end_time >= ? AND a.is_available = TRUE " +
                       "HAVING booked_people < a.max_people";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setDate(1, Date.valueOf(date));
            stmt.setTime(2, Time.valueOf(startTime));
            stmt.setTime(3, Time.valueOf(endTime));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                GuideAvailability a = new GuideAvailability();
                a.setId(rs.getInt("id"));
                a.setGuideId(rs.getInt("guide_id"));
                a.setDate(rs.getDate("date").toLocalDate());
                a.setStartTime(rs.getTime("start_time").toLocalTime());
                a.setEndTime(rs.getTime("end_time").toLocalTime());
                a.setMaxPeople(rs.getInt("max_people"));
                a.setAvailable(rs.getBoolean("is_available"));
                a.setBookedPeople(rs.getInt("booked_people"));
                list.add(a);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public GuideAvailability getById(int id) {
        String query = "SELECT a.*, " +
                       "(SELECT COALESCE(SUM(b.number_of_people), 0) FROM booking_tour b WHERE b.availability_id = a.id AND b.status != 'cancelled') as booked_people " +
                       "FROM guide_availability a WHERE a.id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                GuideAvailability a = new GuideAvailability();
                a.setId(rs.getInt("id"));
                a.setGuideId(rs.getInt("guide_id"));
                a.setDate(rs.getDate("date").toLocalDate());
                a.setStartTime(rs.getTime("start_time").toLocalTime());
                a.setEndTime(rs.getTime("end_time").toLocalTime());
                a.setMaxPeople(rs.getInt("max_people"));
                a.setAvailable(rs.getBoolean("is_available"));
                a.setBookedPeople(rs.getInt("booked_people"));
                return a;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
