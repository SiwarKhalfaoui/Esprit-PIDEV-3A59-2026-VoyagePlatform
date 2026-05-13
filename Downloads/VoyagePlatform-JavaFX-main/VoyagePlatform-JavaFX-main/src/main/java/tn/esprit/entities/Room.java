package tn.esprit.entities;

import java.math.BigDecimal;

public class Room {
    private int id;
    private int roomNumber;
    private int capacity;
    private BigDecimal price;
    private boolean isAvailable;
    private int accommodationId;

    // For displaying accommodation name (not stored in DB)
    private String accommodationName;

    // ========== CONSTRUCTORS ==========

    public Room() {
        this.price = BigDecimal.ZERO;
        this.isAvailable = true;
    }

    public Room(int roomNumber, int capacity, BigDecimal price, int accommodationId) {
        this.roomNumber = roomNumber;
        this.capacity = capacity;
        this.price = price;
        this.accommodationId = accommodationId;
        this.isAvailable = true;
    }

    public Room(int id, int roomNumber, int capacity, BigDecimal price,
                boolean isAvailable, int accommodationId) {
        this.id = id;
        this.roomNumber = roomNumber;
        this.capacity = capacity;
        this.price = price;
        this.isAvailable = isAvailable;
        this.accommodationId = accommodationId;
    }

    // ========== GETTERS & SETTERS ==========

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(int roomNumber) {
        this.roomNumber = roomNumber;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public int getAccommodationId() {
        return accommodationId;
    }

    public void setAccommodationId(int accommodationId) {
        this.accommodationId = accommodationId;
    }

    public String getAccommodationName() {
        return accommodationName;
    }

    public void setAccommodationName(String accommodationName) {
        this.accommodationName = accommodationName;
    }

    // ========== toString() ==========

    @Override
    public String toString() {
        return "Room{" +
                "id=" + id +
                ", roomNumber=" + roomNumber +
                ", capacity=" + capacity +
                ", price=" + price +
                ", isAvailable=" + isAvailable +
                '}';
    }
}