package tn.esprit.services;

import tn.esprit.entities.Voyage;
import tn.esprit.utils.DatabaseConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class VoyageService implements IService<Voyage> {

    private final Connection conn;

    public VoyageService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    @Override
    public void create(Voyage v) throws SQLException {
        String sql = """
            INSERT INTO trip
              (destination, price, devise_cible, start_date, end_date, description)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.getDestination());
            ps.setDouble(2, v.getPrice());
            ps.setString(3, v.getDeviseCible());
            ps.setTimestamp(4, v.getStartDate() != null ? Timestamp.valueOf(v.getStartDate()) : null);
            ps.setTimestamp(5, v.getEndDate() != null ? Timestamp.valueOf(v.getEndDate()) : null);
            ps.setString(6, v.getDescription());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) v.setId(keys.getInt(1));
        }
    }

    @Override
    public void update(Voyage v) throws SQLException {
        String sql = """
            UPDATE trip SET
              destination = ?, price = ?, devise_cible = ?,
              start_date = ?, end_date = ?, description = ?
            WHERE id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getDestination());
            ps.setDouble(2, v.getPrice());
            ps.setString(3, v.getDeviseCible());
            ps.setTimestamp(4, v.getStartDate() != null ? Timestamp.valueOf(v.getStartDate()) : null);
            ps.setTimestamp(5, v.getEndDate() != null ? Timestamp.valueOf(v.getEndDate()) : null);
            ps.setString(6, v.getDescription());
            ps.setInt(7, v.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM trip WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public Voyage findById(int id) throws SQLException {
        String sql = "SELECT * FROM trip WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    @Override
    public List<Voyage> findAll() throws SQLException {
        String sql = "SELECT * FROM trip ORDER BY id DESC";
        List<Voyage> list = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Voyage> searchMulticriteres(String destPattern, Double minPrice, Double maxPrice) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM trip WHERE 1=1 ");
        if (destPattern != null && !destPattern.trim().isEmpty())
            sql.append("AND destination LIKE ? ");
        if (minPrice != null)
            sql.append("AND price >= ? ");
        if (maxPrice != null)
            sql.append("AND price <= ? ");
        sql.append("ORDER BY id DESC");

        List<Voyage> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int i = 1;
            if (destPattern != null && !destPattern.trim().isEmpty())
                ps.setString(i++, "%" + destPattern + "%");
            if (minPrice != null)
                ps.setDouble(i++, minPrice);
            if (maxPrice != null)
                ps.setDouble(i++, maxPrice);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public boolean isDuplicate(Voyage v) throws SQLException {
        String sql = "SELECT COUNT(*) FROM trip WHERE destination = ? AND start_date = ? AND id != ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getDestination());
            ps.setTimestamp(2, v.getStartDate() != null ? Timestamp.valueOf(v.getStartDate()) : null);
            ps.setInt(3, v.getId());
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public String getStatsSummary() throws SQLException {
        String sql = "SELECT COUNT(*) as cnt, AVG(price) as avg_price FROM trip";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return String.format("%d voyages — Prix moyen: %.2f DT",
                        rs.getInt("cnt"),
                        rs.wasNull() ? 0.0 : rs.getDouble("avg_price"));
            }
        } catch (SQLException ignore) {
            return "Statistiques non disponibles.";
        }
        return "0 voyage.";
    }

    private Voyage mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String dest = "Inconnu";
        try { dest = rs.getString("destination"); } catch (Exception e) {}

        double price = 0.0;
        try { price = rs.getDouble("price"); }
        catch (SQLException e1) {
            try { price = rs.getDouble("prix"); } catch (Exception e2) {}
        }

        String devise = "TND";
        try { devise = rs.getString("devise_cible"); } catch (Exception e) {}

        LocalDateTime start = null;
        try {
            Timestamp t = rs.getTimestamp("start_date");
            if (t != null) start = t.toLocalDateTime();
        } catch (Exception e) {}

        LocalDateTime end = null;
        try {
            Timestamp t = rs.getTimestamp("end_date");
            if (t != null) end = t.toLocalDateTime();
        } catch (Exception e) {}

        String desc = "";
        try { desc = rs.getString("description"); } catch (Exception e) {}

        return new Voyage(id, dest, price, devise, start, end, desc);
    }
}