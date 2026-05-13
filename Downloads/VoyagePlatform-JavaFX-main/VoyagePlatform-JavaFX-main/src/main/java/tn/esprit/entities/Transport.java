package tn.esprit.entities;

/**
 * Extends BaseEntity → gets id, createdAt, updatedAt for free.
 */
public class Transport extends BaseEntity {

    private String  type;
    private String  companyName;
    private String  departureCity;
    private String  arrivalCity;
    private double  price;
    private Integer durationMinutes;
    private int     availableSeats;
    private String  description;
    private String  imageUrl;
    private String  imageName;
    private String  status;

    public static final String[] VALID_TYPES = {
            "plane", "train", "bus", "ferry", "car_rental"
    };

    public static final String[] VALID_STATUSES = {
            "actif", "inactif"
    };

    // ── Constructors ──────────────────────────────────────────────────────
    public Transport() {
        super();
        this.status = "actif";
    }

    public Transport(int id, String type, String companyName,
                     String departureCity, String arrivalCity,
                     double price, Integer durationMinutes,
                     int availableSeats, String description,
                     String imageUrl, String imageName,
                     String status,
                     java.time.LocalDateTime createdAt,
                     java.time.LocalDateTime updatedAt) {
        super();
        this.id              = id;
        this.createdAt       = createdAt;
        this.updatedAt       = updatedAt;
        this.type            = type;
        this.companyName     = companyName;
        this.departureCity   = departureCity;
        this.arrivalCity     = arrivalCity;
        this.price           = price;
        this.durationMinutes = durationMinutes;
        this.availableSeats  = availableSeats;
        this.description     = description;
        this.imageUrl        = imageUrl;
        this.imageName       = imageName;
        this.status          = status;
    }

    // ── Helper methods ────────────────────────────────────────────────────
    public String getTypeLabel() {
        return switch (type) {
            case "plane"      -> "Avion";
            case "train"      -> "Train";
            case "bus"        -> "Bus";
            case "ferry"      -> "Ferry";
            case "car_rental" -> "Location de voiture";
            default           -> type;
        };
    }

    public String getStatusLabel() {
        return switch (status) {
            case "actif"   -> "Actif";
            case "inactif" -> "Inactif";
            default        -> status;
        };
    }

    public String getDurationFormatted() {
        if (durationMinutes == null || durationMinutes == 0) return "N/A";
        int hours   = durationMinutes / 60;
        int minutes = durationMinutes % 60;
        return String.format("%dh%02d", hours, minutes);
    }

    public String getTypeIcon() {
        return switch (type) {
            case "plane"      -> "✈";
            case "train"      -> "🚂";
            case "bus"        -> "🚌";
            case "ferry"      -> "⛴";
            case "car_rental" -> "🚗";
            default           -> "🚀";
        };
    }

    // ── Getters & Setters ─────────────────────────────────────────────────
    public String getType()                   { return type; }
    public void setType(String type)          { this.type = type; }

    public String getCompanyName()            { return companyName; }
    public void setCompanyName(String n)      { this.companyName = n; }

    public String getDepartureCity()          { return departureCity; }
    public void setDepartureCity(String c)    { this.departureCity = c; }

    public String getArrivalCity()            { return arrivalCity; }
    public void setArrivalCity(String c)      { this.arrivalCity = c; }

    public double getPrice()                  { return price; }
    public void setPrice(double price)        { this.price = price; }

    public Integer getDurationMinutes()       { return durationMinutes; }
    public void setDurationMinutes(Integer d) { this.durationMinutes = d; }

    public int getAvailableSeats()            { return availableSeats; }
    public void setAvailableSeats(int s)      { this.availableSeats = s; }

    public String getDescription()            { return description; }
    public void setDescription(String d)      { this.description = d; }

    public String getImageUrl()               { return imageUrl; }
    public void setImageUrl(String u)         { this.imageUrl = u; }

    public String getImageName()              { return imageName; }
    public void setImageName(String n)        { this.imageName = n; }

    public String getStatus()                 { return status; }
    public void setStatus(String status)      { this.status = status; }

    @Override
    public String toString() {
        return String.format("Transport{id=%d, type='%s', company='%s', %s→%s, %.2f TND [%s]}",
                id, type, companyName, departureCity, arrivalCity, price,
                status != null ? status : "?");
    }
}