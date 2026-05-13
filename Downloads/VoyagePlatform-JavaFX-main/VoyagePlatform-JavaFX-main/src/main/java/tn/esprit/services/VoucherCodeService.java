package tn.esprit.services;

import tn.esprit.entities.VoucherCode;
import tn.esprit.utils.MyConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VoucherCodeService {

    private Connection connection;

    public VoucherCodeService() {
        this.connection = MyConnection.getInstance().getConnection();
    }

    // ========== CREATE ==========

    public void insert(VoucherCode voucher) throws SQLException {
        String query = "INSERT INTO voucher_code (code, value, is_active, expiry_date) VALUES (?, ?, ?, ?)";

        try (PreparedStatement pst = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS)) {
            pst.setString(1, voucher.getCode());
            pst.setBigDecimal(2, voucher.getValue());
            pst.setBoolean(3, voucher.isActive());

            if (voucher.getExpiryDate() != null) {
                pst.setDate(4, Date.valueOf(voucher.getExpiryDate()));
            } else {
                pst.setNull(4, Types.DATE);
            }

            pst.executeUpdate();

            ResultSet rs = pst.getGeneratedKeys();
            if (rs.next()) {
                voucher.setId(rs.getInt(1));
                System.out.println("✅ Voucher inserted with ID: " + voucher.getId());
            }
        }
    }

    // ========== READ ALL ==========

    public List<VoucherCode> getAll() throws SQLException {
        List<VoucherCode> vouchers = new ArrayList<>();
        String query = "SELECT * FROM voucher_code ORDER BY id DESC";

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            while (rs.next()) {
                vouchers.add(mapResultSetToVoucher(rs));
            }
        }

        return vouchers;
    }

    // ========== READ BY ID ==========

    public VoucherCode getById(int id) throws SQLException {
        String query = "SELECT * FROM voucher_code WHERE id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToVoucher(rs);
                }
            }
        }

        return null;
    }

    // ========== READ BY CODE ==========

    public VoucherCode getByCode(String code) throws SQLException {
        String query = "SELECT * FROM voucher_code WHERE code = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setString(1, code);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToVoucher(rs);
                }
            }
        }

        return null;
    }

    // ========== GET ACTIVE VOUCHERS ==========

    public List<VoucherCode> getActiveVouchers() throws SQLException {
        List<VoucherCode> vouchers = new ArrayList<>();
        String query = "SELECT * FROM voucher_code WHERE is_active = TRUE AND (expiry_date IS NULL OR expiry_date >= CURDATE())";

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(query)) {

            while (rs.next()) {
                vouchers.add(mapResultSetToVoucher(rs));
            }
        }

        return vouchers;
    }

    // ========== UPDATE ==========

    public void update(VoucherCode voucher) throws SQLException {
        String query = "UPDATE voucher_code SET code = ?, value = ?, is_active = ?, expiry_date = ? WHERE id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setString(1, voucher.getCode());
            pst.setBigDecimal(2, voucher.getValue());
            pst.setBoolean(3, voucher.isActive());

            if (voucher.getExpiryDate() != null) {
                pst.setDate(4, Date.valueOf(voucher.getExpiryDate()));
            } else {
                pst.setNull(4, Types.DATE);
            }

            pst.setInt(5, voucher.getId());

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Voucher updated: " + voucher.getCode());
            } else {
                System.out.println("❌ Voucher not found with ID: " + voucher.getId());
            }
        }
    }

    // ========== DELETE ==========

    public void delete(int id) throws SQLException {
        String query = "DELETE FROM voucher_code WHERE id = ?";

        try (PreparedStatement pst = connection.prepareStatement(query)) {
            pst.setInt(1, id);

            int rowsAffected = pst.executeUpdate();
            if (rowsAffected > 0) {
                System.out.println("✅ Voucher deleted with ID: " + id);
            } else {
                System.out.println("❌ Voucher not found with ID: " + id);
            }
        }
    }

    // ========== HELPER METHODS ==========

    private VoucherCode mapResultSetToVoucher(ResultSet rs) throws SQLException {
        VoucherCode voucher = new VoucherCode();
        voucher.setId(rs.getInt("id"));
        voucher.setCode(rs.getString("code"));
        voucher.setValue(rs.getBigDecimal("value"));
        voucher.setActive(rs.getBoolean("is_active"));

        Date expiryDate = rs.getDate("expiry_date");
        if (expiryDate != null) {
            voucher.setExpiryDate(expiryDate.toLocalDate());
        }

        return voucher;
    }
}