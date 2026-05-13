package tn.esprit.services;

import tn.esprit.entities.Reservation;
import tn.esprit.utils.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservationService implements IService<Reservation> {

    private final Connection conn;

    public ReservationService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    @Override
    public void create(Reservation r) throws SQLException {
        String sql = """
            INSERT INTO reservation
              (trip_id, date_reservation, nb_persons, total_price, payment_method, status, user_id)
            VALUES (?, ?, ?, ?, ?, ?, 1)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getVoyageId());
            if (r.getDate() != null)
                ps.setDate(2, Date.valueOf(r.getDate()));
            else
                ps.setNull(2, Types.DATE);
            ps.setInt(3, r.getNbPersonnes());
            ps.setDouble(4, r.getTotal());
            ps.setString(5, r.getPaiement());
            ps.setString(6, r.getStatut());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) r.setId(keys.getInt(1));
        }
    }

    @Override
    public void update(Reservation r) throws SQLException {
        String sql = """
            UPDATE reservation SET
              trip_id = ?, date_reservation = ?, nb_persons = ?,
              total_price = ?, payment_method = ?, status = ?
            WHERE id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getVoyageId());
            if (r.getDate() != null)
                ps.setDate(2, Date.valueOf(r.getDate()));
            else
                ps.setNull(2, Types.DATE);
            ps.setInt(3, r.getNbPersonnes());
            ps.setDouble(4, r.getTotal());
            ps.setString(5, r.getPaiement());
            ps.setString(6, r.getStatut());
            ps.setInt(7, r.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM reservation WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public Reservation findById(int id) throws SQLException {
        String sql = "SELECT * FROM reservation WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    @Override
    public List<Reservation> findAll() throws SQLException {
        String sql = "SELECT * FROM reservation ORDER BY id DESC";
        List<Reservation> list = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public List<Reservation> search(String statutQuery) throws SQLException {
        String sql = "SELECT * FROM reservation WHERE status LIKE ? ORDER BY id DESC";
        List<Reservation> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + statutQuery + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    public boolean isDuplicate(Reservation r) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM reservation
            WHERE trip_id = ? AND date_reservation = ? AND nb_persons = ? AND id != ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getVoyageId());
            if (r.getDate() != null)
                ps.setDate(2, Date.valueOf(r.getDate()));
            else
                ps.setDate(2, Date.valueOf(LocalDate.now()));
            ps.setInt(3, r.getNbPersonnes());
            ps.setInt(4, r.getId());
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public String getStatsSummary() throws SQLException {
        String sql = "SELECT COUNT(*) as cnt, SUM(total_price) as sum_total FROM reservation";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return String.format("%d réservation(s) — Revenu total : %.2f DT",
                        rs.getInt("cnt"),
                        rs.wasNull() ? 0.0 : rs.getDouble("sum_total"));
            }
        }
        return "0 réservation(s) — Revenu total : 0.00 DT";
    }

    // ── Transport Module Booking ─────────────────────────────────────────
    public void book(Reservation r) throws SQLException {
        create(r);
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        return new Reservation(
                rs.getInt("id"),
                rs.getInt("trip_id"),
                rs.getDate("date_reservation") != null ? rs.getDate("date_reservation").toLocalDate() : null,
                rs.getInt("nb_persons"),
                rs.getDouble("total_price"),
                rs.getString("payment_method"),
                rs.getString("status"),
                null,
                null
        );
    }
}