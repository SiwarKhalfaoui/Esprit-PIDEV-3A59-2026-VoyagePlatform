package tn.esprit.entities;

import java.time.LocalDateTime;

public class BookingTour {

    private int           id;
    private int           guideId;
    private Integer       availabilityId;
    private String        tourTitle;      // from JOIN with tour table
    private String        travelerName;
    private String        travelerEmail;
    private String        travelerPhone;
    private int           numberOfPeople;
    private double        totalPrice;
    private String        status;         // pending | confirmed | cancelled
    private String        meetingLink;
    private String        meetingUuid;
    private LocalDateTime createdAt;

    public BookingTour() {}

    public int           getId()                              { return id; }
    public void          setId(int id)                        { this.id = id; }
    public int           getGuideId()                         { return guideId; }
    public void          setGuideId(int guideId)              { this.guideId = guideId; }
    public Integer       getAvailabilityId()                  { return availabilityId; }
    public void          setAvailabilityId(Integer a)         { this.availabilityId = a; }
    public String        getTourTitle()                       { return tourTitle; }
    public void          setTourTitle(String t)               { this.tourTitle = t; }
    public String        getTravelerName()                    { return travelerName; }
    public void          setTravelerName(String n)            { this.travelerName = n; }
    public String        getTravelerEmail()                   { return travelerEmail; }
    public void          setTravelerEmail(String e)           { this.travelerEmail = e; }
    public String        getTravelerPhone()                   { return travelerPhone; }
    public void          setTravelerPhone(String p)           { this.travelerPhone = p; }
    public int           getNumberOfPeople()                  { return numberOfPeople; }
    public void          setNumberOfPeople(int n)             { this.numberOfPeople = n; }
    public double        getTotalPrice()                      { return totalPrice; }
    public void          setTotalPrice(double p)              { this.totalPrice = p; }
    public String        getStatus()                          { return status; }
    public void          setStatus(String s)                  { this.status = s; }
    public String        getMeetingLink()                     { return meetingLink; }
    public void          setMeetingLink(String m)             { this.meetingLink = m; }
    public String        getMeetingUuid()                     { return meetingUuid; }
    public void          setMeetingUuid(String u)             { this.meetingUuid = u; }
    public LocalDateTime getCreatedAt()                       { return createdAt; }
    public void          setCreatedAt(LocalDateTime d)        { this.createdAt = d; }

    public String getStatusLabel() {
        String s = (status == null) ? "" : status.toLowerCase();
        switch (s) {
            case "confirmed": return "✅ Confirmed";
            case "cancelled": return "❌ Cancelled";
            default:          return "⏳ Pending";
        }
    }

    public String getFormattedPrice() {
        return String.format("%.2f TND", totalPrice);
    }
}
