package tn.esprit.entities;

import java.time.LocalDateTime;

public class Tour {
    private int           id;
    private String        title;
    private String        description;
    private double        price;
    private int           duration;
    private String        location;
    private Double        locationLat;
    private Double        locationLng;
    private int           views;
    private LocalDateTime createdAt;
    private boolean       isActive;
    private String        imagePath;
    private Guide         guide;
    private TourCategory  category;

    public Tour() {
        this.createdAt = LocalDateTime.now();
        this.isActive = true;
        this.views = 0;
    }

    public Tour(int id, String title, String description, double price,
                int duration, String location, int views,
                LocalDateTime createdAt, boolean isActive,String imagePath,
                Guide guide, TourCategory category) {
        this.id          = id;
        this.title       = title;
        this.description = description;
        this.price       = price;
        this.duration    = duration;
        this.location    = location;
        this.views       = views;
        this.createdAt   = createdAt;
        this.isActive    = isActive;
        this.imagePath    = imagePath;
        this.guide       = guide;
        this.category    = category;
    }

    public int    getId()         { return id; }
    public void   setId(int id)   { this.id = id; }
    public String getTitle()               { return title; }
    public void   setTitle(String title)   { this.title = title.trim(); }

    public String getDescription()                   { return description; }
    public void   setDescription(String description) { this.description = description.trim(); }

    public double getPrice()             { return price; }
    public void   setPrice(double price) { this.price = price; }

    public int  getDuration()             { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    public String getLocation()                { return location; }
    public void   setLocation(String location) { this.location = location.trim(); }

    public Double getLocationLat()                   { return locationLat; }
    public void   setLocationLat(Double locationLat) { this.locationLat = locationLat; }

    public Double getLocationLng()                   { return locationLng; }
    public void   setLocationLng(Double locationLng) { this.locationLng = locationLng; }

    public int  getViews()          { return views; }
    public void setViews(int views) { this.views = Math.max(0, views); }
    public void incrementViews()    { this.views++; }

    public LocalDateTime getCreatedAt()                        { return createdAt; }
    public void          setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isActive()                { return isActive; }
    public void    setActive(boolean active) { this.isActive = active; }


    public String getImagePath() { return imagePath; }
    public void      setImagePath(String imagePath) { this.imagePath = imagePath; }

    public Guide getGuide()            { return guide; }
    public void  setGuide(Guide guide) { this.guide = guide; }

    public TourCategory getCategory()                { return category; }
    public void         setCategory(TourCategory cat){ this.category = cat; }

    public String getCategoryName() {
        return category != null ? category.getName() : "—";
    }

    public String getGuideName() {
        return guide != null ? guide.getFullName() : "—";
    }

    @Override
    public String toString() {
        return title != null ? title : "Tour #" + id;
    }
}

