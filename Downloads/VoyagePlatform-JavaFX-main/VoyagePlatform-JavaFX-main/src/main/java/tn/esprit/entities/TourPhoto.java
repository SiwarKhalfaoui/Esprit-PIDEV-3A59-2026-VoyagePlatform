package tn.esprit.entities;

public class TourPhoto {

    private int     id;
    private int     tourId;
    private String  imagePath;
    private boolean isCover;
    private int     sortOrder;

    public TourPhoto() {}

    public TourPhoto(int id, int tourId, String imagePath, boolean isCover, int sortOrder) {
        this.id        = id;
        this.tourId    = tourId;
        this.imagePath = imagePath;
        this.isCover   = isCover;
        this.sortOrder = sortOrder;
    }

    // For new unsaved photos (no id yet)
    public TourPhoto(String imagePath) {
        this.imagePath = imagePath;
        this.isCover   = false;
    }

    public int    getId()                  { return id; }
    public void   setId(int id)            { this.id = id; }

    public int    getTourId()              { return tourId; }
    public void   setTourId(int tourId)    { this.tourId = tourId; }

    public String getImagePath()                     { return imagePath; }
    public void   setImagePath(String imagePath)     { this.imagePath = imagePath; }

    public boolean isCover()                   { return isCover; }
    public void    setCover(boolean cover)     { this.isCover = cover; }

    public int  getSortOrder()                 { return sortOrder; }
    public void setSortOrder(int sortOrder)    { this.sortOrder = sortOrder; }
}
