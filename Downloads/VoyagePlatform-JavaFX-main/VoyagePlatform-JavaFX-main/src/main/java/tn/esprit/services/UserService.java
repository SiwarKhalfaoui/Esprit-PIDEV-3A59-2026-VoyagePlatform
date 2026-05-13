package tn.esprit.services;

import tn.esprit.entities.User;
import tn.esprit.utils.DatabaseConnection;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserService implements IService<User> {

    private final Connection conn;
    private final String roleColumn;
    private final String passwordColumn;

    public UserService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
        this.roleColumn = detectRoleColumn();
        this.passwordColumn = detectPasswordColumn();
    }

    @Override
    public void create(User user) throws SQLException {
        String sql = "INSERT INTO `users` " +
                "(email, " + roleColumn + ", " + passwordColumn + ", nom, prenom, tel) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getRoles());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getNom());
            ps.setString(5, user.getPrenom());
            ps.setString(6, user.getTel());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                user.setId(keys.getInt(1));
            }
        }
    }

    @Override
    public void update(User user) throws SQLException {
        String sql = "UPDATE `users` SET email = ?, " + roleColumn + " = ?, " + passwordColumn + " = ?, nom = ?, prenom = ?, tel = ? " +
                "WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getEmail());
            ps.setString(2, user.getRoles());
            ps.setString(3, user.getPassword());
            ps.setString(4, user.getNom());
            ps.setString(5, user.getPrenom());
            ps.setString(6, user.getTel());
            ps.setInt(7, user.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM `users` WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public User findById(int id) throws SQLException {
        String sql = "SELECT * FROM `users` WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        }
        return null;
    }

    @Override
    public List<User> findAll() throws SQLException {
        return executeQuery("SELECT * FROM `users` ORDER BY id DESC");
    }

    public List<User> search(String query) throws SQLException {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        String sql = "SELECT * FROM `users` WHERE " +
                "email LIKE ? OR nom LIKE ? OR prenom LIKE ? OR tel LIKE ? " +
                "ORDER BY id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + query.trim() + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            ResultSet rs = ps.executeQuery();
            return mapResultSet(rs);
        }
    }

    public boolean isEmailTaken(User user) throws SQLException {
        String sql = "SELECT COUNT(*) FROM `users` WHERE email = ? AND id != ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getEmail());
            ps.setInt(2, user.getId());
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public boolean existsByEmail(String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM `users` WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    public void updatePasswordByEmail(String email, String newPassword) throws SQLException {
        String sql = "UPDATE `users` SET " + passwordColumn + " = ? WHERE email = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setString(2, email);
            ps.executeUpdate();
        }
    }

    public Optional<User> authenticate(String email, String password) throws SQLException {
        String sql = "SELECT * FROM `users` WHERE email = ? AND " + passwordColumn + " = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        }
    }

    private List<User> executeQuery(String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            return mapResultSet(rs);
        }
    }

    private List<User> mapResultSet(ResultSet rs) throws SQLException {
        List<User> users = new ArrayList<>();
        while (rs.next()) {
            users.add(mapRow(rs));
        }
        return users;
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("email"),
                rs.getString(roleColumn),
                rs.getString(passwordColumn),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getString("tel")
        );
    }

    private String detectRoleColumn() {
        try {
            DatabaseMetaData metadata = conn.getMetaData();
            String catalog = conn.getCatalog();
            if (hasColumn(metadata, catalog, "users", "roles")) {
                return "roles";
            }
            if (hasColumn(metadata, catalog, "users", "role")) {
                return "role";
            }
        } catch (SQLException ignored) {
        }
        return "roles";
    }

    private String detectPasswordColumn() {
        try {
            DatabaseMetaData metadata = conn.getMetaData();
            String catalog = conn.getCatalog();
            if (hasColumn(metadata, catalog, "users", "password")) {
                return "password";
            }
            if (hasColumn(metadata, catalog, "users", "mot_de_passe")) {
                return "mot_de_passe";
            }
            if (hasColumn(metadata, catalog, "users", "motdepasse")) {
                return "motdepasse";
            }
            if (hasColumn(metadata, catalog, "users", "mdp")) {
                return "mdp";
            }
            if (hasColumn(metadata, catalog, "users", "pass")) {
                return "pass";
            }
        } catch (SQLException ignored) {
        }
        return "password";
    }

    private boolean hasColumn(DatabaseMetaData metadata, String catalog, String tableName, String columnName)
            throws SQLException {
        try (ResultSet rs = metadata.getColumns(catalog, null, tableName, columnName)) {
            return rs.next();
        }
    }
}
