package tn.esprit.entities;

public class Amenity {
    private int id;
    private String name;

    // ========== CONSTRUCTORS ==========

    public Amenity() {
    }

    public Amenity(String name) {
        this.name = name;
    }

    public Amenity(int id, String name) {
        this.id = id;
        this.name = name;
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

    // ========== toString() ==========

    @Override
    public String toString() {
        return "Amenity{" +
                "id=" + id +
                ", name='" + name + '\'' +
                '}';
    }
}