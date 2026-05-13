package tn.esprit.services;

import tn.esprit.entities.Transport;
import tn.esprit.entities.TransportSchedule;
import tn.esprit.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Full CRUD service for Transport + TransportSchedule.
 * Validation is delegated to TransportValidator — this class handles only DB operations.
 */
public class TransportService implements IService<Transport> {

    private final Connection conn;

    public TransportService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    // ════════════════════════════════════════════════════════════════════
    // INTERNAL VALIDATION (kept here for service-layer safety net)
    // ════════════════════════════════════════════════════════════════════

    private void validateTransport(Transport t) {
        boolean validType = false;
        for (String vt : Transport.VALID_TYPES)
            if (vt.equalsIgnoreCase(t.getType())) { validType = true; break; }  // FIXED: case-insensitive
        if (!validType)
            throw new IllegalArgumentException(
                    "Type invalide. Choisissez : plane, train, bus, ferry, car_rental");

        if (t.getCompanyName() == null || t.getCompanyName().trim().length() < 2)
            throw new IllegalArgumentException(
                    "Le nom de la compagnie doit contenir au moins 2 caractères.");

        if (t.getPrice() <= 0)
            throw new IllegalArgumentException(
                    "Le prix doit être strictement supérieur à 0 TND.");

        if (t.getPrice() > 10000)
            throw new IllegalArgumentException(
                    "Le prix ne peut pas dépasser 10 000 TND.");

        if (t.getAvailableSeats() < 1 || t.getAvailableSeats() > 500)
            throw new IllegalArgumentException(
                    "Le nombre de sièges doit être compris entre 1 et 500.");

        if (t.getDepartureCity() != null && t.getArrivalCity() != null
                && t.getDepartureCity().trim()
                .equalsIgnoreCase(t.getArrivalCity().trim()))
            throw new IllegalArgumentException(
                    "La ville de départ et la ville d'arrivée ne peuvent pas être identiques.");
    }

    private void validateSchedule(TransportSchedule s) {
        if (s.getDepartureTime() != null && s.getArrivalTime() != null)
            if (!s.getArrivalTime().isAfter(s.getDepartureTime()))
                throw new IllegalArgumentException(
                        "L'heure d'arrivée doit être postérieure à l'heure de départ.");

        if (s.getDepartureDate() != null)
            if (s.getDepartureDate().isBefore(LocalDate.now()))
                throw new IllegalArgumentException(
                        "La date de départ ne peut pas être dans le passé.");
    }

    // ════════════════════════════════════════════════════════════════════
    // UNIQUENESS CHECK
    // ════════════════════════════════════════════════════════════════════

    public boolean isDuplicate(Transport t) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM transport
            WHERE LOWER(company_name)   = LOWER(?)
              AND LOWER(departure_city) = LOWER(?)
              AND LOWER(arrival_city)   = LOWER(?)
              AND id != ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getCompanyName().trim());
            ps.setString(2, t.getDepartureCity().trim());
            ps.setString(3, t.getArrivalCity().trim());
            ps.setInt(4, t.getId());
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // STATISTICS
    // ════════════════════════════════════════════════════════════════════

    public String getStatsSummary() throws SQLException {
        String sql = """
            SELECT
              COUNT(*)                    AS total,
              ROUND(AVG(price), 2)        AS avg_price,
              SUM(available_seats)        AS total_seats,
              SUM(CASE WHEN type='plane'      THEN 1 ELSE 0 END) AS planes,
              SUM(CASE WHEN type='train'      THEN 1 ELSE 0 END) AS trains,
              SUM(CASE WHEN type='bus'        THEN 1 ELSE 0 END) AS buses,
              SUM(CASE WHEN type='ferry'      THEN 1 ELSE 0 END) AS ferries,
              SUM(CASE WHEN type='car_rental' THEN 1 ELSE 0 END) AS cars
            FROM transport
            """;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return String.format("""
                    Statistiques des transports
                    ─────────────────────────────
                    Total transports  : %d
                    Prix moyen        : %.2f TND
                    Places totales    : %d

                    Avions            : %d
                    Trains            : %d
                    Bus               : %d
                    Ferrys            : %d
                    Locations         : %d
                    """,
                        rs.getInt("total"),
                        rs.getDouble("avg_price"),
                        rs.getInt("total_seats"),
                        rs.getInt("planes"),
                        rs.getInt("trains"),
                        rs.getInt("buses"),
                        rs.getInt("ferries"),
                        rs.getInt("cars")
                );
            }
        }
        return "Aucune donnée.";
    }

    public List<Object[]> getCountByType() throws SQLException {
        String sql = """
            SELECT type, COUNT(*) AS cnt
            FROM transport
            GROUP BY type
            ORDER BY cnt DESC
            """;
        List<Object[]> data = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String type = rs.getString("type");
                String label = switch (type) {
                    case "plane"      -> "Avion";
                    case "train"      -> "Train";
                    case "bus"        -> "Bus";
                    case "ferry"      -> "Ferry";
                    case "car_rental" -> "Location";
                    default           -> type;
                };
                data.add(new Object[]{label, rs.getInt("cnt")});
            }
        }
        return data;
    }

    public List<Object[]> getPriceDistribution() throws SQLException {
        String sql = """
            SELECT
              CASE
                WHEN price < 50   THEN '0 - 49 TND'
                WHEN price < 100  THEN '50 - 99 TND'
                WHEN price < 200  THEN '100 - 199 TND'
                WHEN price < 500  THEN '200 - 499 TND'
                ELSE               '500+ TND'
              END AS range_label,
              COUNT(*) AS cnt
            FROM transport
            GROUP BY range_label
            ORDER BY MIN(price) ASC
            """;
        List<Object[]> data = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                data.add(new Object[]{rs.getString("range_label"), rs.getInt("cnt")});
            }
        }
        return data;
    }

    // ════════════════════════════════════════════════════════════════════
    // TRANSPORT CRUD
    // ════════════════════════════════════════════════════════════════════

    @Override
    public void create(Transport t) throws SQLException {
        validateTransport(t);
        if (isDuplicate(t))
            throw new IllegalArgumentException(
                    "Un transport existe déjà pour cette compagnie sur cet itinéraire.");

        String sql = """
            INSERT INTO transport
              (type, company_name, departure_city, arrival_city,
               price, duration_minutes, available_seats,
               description, image_url, image_name, status, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """;
        try (PreparedStatement ps =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getType() != null ? t.getType().toLowerCase() : null);  // FIXED: force lowercase
            ps.setString(2, t.getCompanyName());
            ps.setString(3, t.getDepartureCity());
            ps.setString(4, t.getArrivalCity());
            ps.setDouble(5, t.getPrice());
            if (t.getDurationMinutes() != null)
                ps.setInt(6, t.getDurationMinutes());
            else
                ps.setNull(6, Types.INTEGER);
            ps.setInt(7, t.getAvailableSeats());
            ps.setString(8, t.getDescription());
            ps.setString(9, t.getImageUrl());
            ps.setString(10, t.getImageName());
            ps.setString(11, t.getStatus() != null ? t.getStatus() : "actif");
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) t.setId(keys.getInt(1));
        }
    }

    @Override
    public List<Transport> findAll() throws SQLException {
        return executeQuery("SELECT * FROM transport ORDER BY id DESC");
    }

    @Override
    public Transport findById(int id) throws SQLException {
        String sql = "SELECT * FROM transport WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        }
        return null;
    }

    public List<Transport> search(String query, String type,
                                  Double minPrice, Double maxPrice,
                                  String sortBy, String order) throws SQLException {
        String safeSort = switch (sortBy == null ? "id" : sortBy) {
            case "price"       -> "price";
            case "companyName" -> "company_name";
            case "createdAt"   -> "created_at";
            default            -> "id";
        };
        String safeOrder = "ASC".equalsIgnoreCase(order) ? "ASC" : "DESC";

        StringBuilder sql = new StringBuilder("SELECT * FROM transport WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(
                    " AND (company_name LIKE ? OR departure_city LIKE ? OR arrival_city LIKE ?)");
            String like = "%" + query.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (type != null && !type.isBlank()) {
            sql.append(" AND LOWER(type) = LOWER(?)");  // FIXED: case-insensitive comparison
            params.add(type);
        }
        if (minPrice != null) {
            sql.append(" AND price >= ?");
            params.add(minPrice);
        }
        if (maxPrice != null) {
            sql.append(" AND price <= ?");
            params.add(maxPrice);
        }
        sql.append(" ORDER BY ").append(safeSort).append(" ").append(safeOrder);

        System.out.println("[DEBUG] SQL: " + sql.toString());
        System.out.println("[DEBUG] Params: " + params);

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++)
                ps.setObject(i + 1, params.get(i));
            ResultSet rs = ps.executeQuery();
            List<Transport> results = mapResultSet(rs);
            System.out.println("[DEBUG] Results count: " + results.size());
            return results;
        }
    }

    @Override
    public void update(Transport t) throws SQLException {
        validateTransport(t);
        if (isDuplicate(t))
            throw new IllegalArgumentException(
                    "Un transport existe déjà pour cette compagnie sur cet itinéraire.");

        String sql = """
            UPDATE transport SET
              type = ?, company_name = ?, departure_city = ?,
              arrival_city = ?, price = ?, duration_minutes = ?,
              available_seats = ?, description = ?,
              image_url = ?, image_name = ?, status = ?, updated_at = NOW()
            WHERE id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getType() != null ? t.getType().toLowerCase() : null);  // FIXED: force lowercase
            ps.setString(2, t.getCompanyName());
            ps.setString(3, t.getDepartureCity());
            ps.setString(4, t.getArrivalCity());
            ps.setDouble(5, t.getPrice());
            if (t.getDurationMinutes() != null)
                ps.setInt(6, t.getDurationMinutes());
            else
                ps.setNull(6, Types.INTEGER);
            ps.setInt(7, t.getAvailableSeats());
            ps.setString(8, t.getDescription());
            ps.setString(9, t.getImageUrl());
            ps.setString(10, t.getImageName());
            ps.setString(11, t.getStatus() != null ? t.getStatus() : "actif");
            ps.setInt(12, t.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM transport WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // SCHEDULE CRUD
    // ════════════════════════════════════════════════════════════════════

    public void createSchedule(TransportSchedule s) throws SQLException {
        validateSchedule(s);
        String sql = """
            INSERT INTO transport_schedule
              (transport_id, departure_time, arrival_time,
               available_seats, status)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getTransportId());
            ps.setTimestamp(2, Timestamp.valueOf(s.getDepartureTime()));
            ps.setTimestamp(3, Timestamp.valueOf(s.getArrivalTime()));
            ps.setInt(4, s.getAvailableSeats());
            ps.setString(5, s.getStatus());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) s.setId(keys.getInt(1));
        }
    }

    public List<TransportSchedule> findSchedulesByTransport(int transportId)
            throws SQLException {
        String sql = """
            SELECT * FROM transport_schedule
            WHERE transport_id = ?
            ORDER BY departure_time ASC
            """;
        List<TransportSchedule> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transportId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapScheduleRow(rs));
            }
        }
        return list;
    }

    public void updateSchedule(TransportSchedule s) throws SQLException {
        validateSchedule(s);
        String sql = """
            UPDATE transport_schedule SET
              departure_time = ?, arrival_time = ?,
              available_seats = ?, status = ?
            WHERE id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(s.getDepartureTime()));
            ps.setTimestamp(2, Timestamp.valueOf(s.getArrivalTime()));
            ps.setInt(3, s.getAvailableSeats());
            ps.setString(4, s.getStatus());
            ps.setInt(5, s.getId());
            ps.executeUpdate();
        }
    }

    public void deleteSchedule(int scheduleId) throws SQLException {
        String sql = "DELETE FROM transport_schedule WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            ps.executeUpdate();
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // FRONT-OFFICE METHODS
    // ════════════════════════════════════════════════════════════════════

    public List<Transport> searchClient(String query, String type,
                                        String departureCity, String arrivalCity,
                                        Double maxPrice) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM transport WHERE status = 'actif'");
        List<Object> params = new ArrayList<>();

        if (query != null && !query.isBlank()) {
            sql.append(" AND company_name LIKE ?");
            params.add("%" + query.trim() + "%");
        }
        if (type != null && !type.isBlank()) {
            sql.append(" AND LOWER(type) = LOWER(?)");  // FIXED: case-insensitive
            params.add(type);
        }
        if (departureCity != null && !departureCity.isBlank()) {
            sql.append(" AND LOWER(departure_city) LIKE LOWER(?)");
            params.add("%" + departureCity.trim() + "%");
        }
        if (arrivalCity != null && !arrivalCity.isBlank()) {
            sql.append(" AND LOWER(arrival_city) LIKE LOWER(?)");
            params.add("%" + arrivalCity.trim() + "%");
        }
        if (maxPrice != null) {
            sql.append(" AND price <= ?");
            params.add(maxPrice);
        }
        sql.append(" ORDER BY price ASC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++)
                ps.setObject(i + 1, params.get(i));
            return mapResultSet(ps.executeQuery());
        }
    }

    public List<TransportSchedule> findAvailableSchedules(int transportId) throws SQLException {
        String sql = """
            SELECT * FROM transport_schedule
            WHERE transport_id = ?
              AND status       = 'scheduled'
              AND DATE(departure_time) >= CURDATE()
              AND available_seats > 0
            ORDER BY departure_time ASC
            """;
        List<TransportSchedule> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, transportId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapScheduleRow(rs));
            }
        }
        return list;
    }

    public List<String> findDistinctCities(String column) throws SQLException {
        String safeCol = column.equals("arrival_city") ? "arrival_city" : "departure_city";
        String sql = "SELECT DISTINCT " + safeCol
                + " FROM transport WHERE status = 'actif' ORDER BY " + safeCol + " ASC";
        List<String> list = new ArrayList<>();
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(rs.getString(1));
        }
        return list;
    }

    // ════════════════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ════════════════════════════════════════════════════════════════════

    private List<Transport> executeQuery(String sql) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return mapResultSet(rs);
        }
    }

    private List<Transport> mapResultSet(ResultSet rs) throws SQLException {
        List<Transport> list = new ArrayList<>();
        while (rs.next()) list.add(mapRow(rs));
        return list;
    }

    private Transport mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        int duration        = rs.getInt("duration_minutes");

        return new Transport(
                rs.getInt("id"),
                rs.getString("type"),
                rs.getString("company_name"),
                rs.getString("departure_city"),
                rs.getString("arrival_city"),
                rs.getDouble("price"),
                rs.wasNull() ? null : duration,
                rs.getInt("available_seats"),
                rs.getString("description"),
                rs.getString("image_url"),
                rs.getString("image_name"),
                rs.getString("status"),
                createdTs != null ? createdTs.toLocalDateTime() : null,
                updatedTs != null ? updatedTs.toLocalDateTime() : null
        );
    }

    private TransportSchedule mapScheduleRow(ResultSet rs) throws SQLException {
        return new TransportSchedule(
                rs.getInt("id"),
                rs.getInt("transport_id"),
                rs.getTimestamp("departure_time").toLocalDateTime(),
                rs.getTimestamp("arrival_time").toLocalDateTime(),
                rs.getInt("available_seats"),
                rs.getString("status")
        );
    }
}