package tn.esprit.entities;

import java.time.LocalDateTime;

public class Destination {

    private int id;
    private String name;
    private String slug;
    private String country;
    private String description;
    private String imageName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Destination() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Destination(String name, String country, String description) {
        this.name = name;
        this.country = country;
        this.description = description;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Destination(int id, String name, String country) {
        this.id = id;
        this.name = name;
        this.country = country;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageName() { return imageName; }
    public void setImageName(String imageName) { this.imageName = imageName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /**
     * Returns the filesystem path for JavaFX Image loading.
     * Images are stored in src/main/resources/images/destinations/
     */
    public String getImagePath() {
        String img = getImageName();
        if (img == null || img.isEmpty()) {
            return null;
        }
        return "src/main/resources/images/destinations/" + img;
    }

    @Override
    public String toString() {
        return "Destination{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", country='" + country + '\'' +
                '}';
    }
}