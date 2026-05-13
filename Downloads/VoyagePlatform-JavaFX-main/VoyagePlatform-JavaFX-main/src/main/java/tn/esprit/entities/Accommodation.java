package tn.esprit.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Accommodation {
    private int id;
    private String name;
    private String slug;
    private String type;
    private String address;
    private BigDecimal price;
    private String imageName;
    private Double latitude;
    private Double longitude;
    private int destinationId;
    private LocalDateTime updatedAt;

    // For displaying destination name (not stored in DB)
    private String destinationName;

    // ========== CONSTRUCTORS ==========

    public Accommodation() {
        this.price = BigDecimal.ZERO;
        this.updatedAt = LocalDateTime.now();
    }

    public Accommodation(String name, String type, String address, int destinationId) {
        this.name = name;
        this.type = type;
        this.address = address;
        this.destinationId = destinationId;
        this.price = BigDecimal.ZERO;
        this.updatedAt = LocalDateTime.now();
    }

    public Accommodation(int id, String name, String slug, String type, String address,
                         BigDecimal price, int destinationId) {
        this.id = id;
        this.name = name;
        this.slug = slug;
        this.type = type;
        this.address = address;
        this.price = price;
        this.destinationId = destinationId;
        this.updatedAt = LocalDateTime.now();
    }

    // ========== GETTERS & SETTERS ==========

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public int getDestinationId() {
        return destinationId;
    }

    public void setDestinationId(int destinationId) {
        this.destinationId = destinationId;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getDestinationName() {
        return destinationName;
    }

    public void setDestinationName(String destinationName) {
        this.destinationName = destinationName;
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }

    /**
     * Returns the full image path for JavaFX Image loading
     */
    public String getImagePath() {
        if (imageName == null || imageName.isEmpty()) {
            return null;
        }
        return "file:uploads/accommodations/" + imageName;
    }

    // ========== toString() ==========

    @Override
    public String toString() {
        return "Accommodation{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", price=" + price +
                '}';
    }
}