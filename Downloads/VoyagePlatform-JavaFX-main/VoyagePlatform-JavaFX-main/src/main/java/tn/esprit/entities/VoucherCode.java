package tn.esprit.entities;

import java.math.BigDecimal;
import java.time.LocalDate;

public class VoucherCode {
    private int id;
    private String code;
    private BigDecimal value;
    private boolean isActive;
    private LocalDate expiryDate;

    // ========== CONSTRUCTORS ==========

    public VoucherCode() {
        this.isActive = true;
    }

    public VoucherCode(String code, BigDecimal value, LocalDate expiryDate) {
        this.code = code;
        this.value = value;
        this.expiryDate = expiryDate;
        this.isActive = true;
    }

    public VoucherCode(int id, String code, BigDecimal value, boolean isActive, LocalDate expiryDate) {
        this.id = id;
        this.code = code;
        this.value = value;
        this.isActive = isActive;
        this.expiryDate = expiryDate;
    }

    // ========== GETTERS & SETTERS ==========

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    // ========== BUSINESS LOGIC ==========

    public boolean isValid() {
        return isActive && (expiryDate == null || !LocalDate.now().isAfter(expiryDate));
    }

    // ========== toString() ==========

    @Override
    public String toString() {
        return "VoucherCode{" +
                "id=" + id +
                ", code='" + code + '\'' +
                ", value=" + value +
                ", isActive=" + isActive +
                ", expiryDate=" + expiryDate +
                '}';
    }
}