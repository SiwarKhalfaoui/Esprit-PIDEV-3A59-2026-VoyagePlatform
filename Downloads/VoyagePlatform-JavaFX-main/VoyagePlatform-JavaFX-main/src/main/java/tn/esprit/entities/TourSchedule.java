package tn.esprit.entities;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Mirrors the `tour_schedule` table.
 *
 * Workflow:
 *  PENDING          → Admin just assigned
 *  CONFIRMED        → Guide accepted
 *  REJECTED         → Guide rejected → admin must reassign
 *  CHANGE_REQUESTED → Guide proposed new date/time → admin decides
 *  CHANGE_ACCEPTED  → Admin accepted proposal (schedule updated)
 *  CHANGE_REJECTED  → Admin kept original (guide must now accept or reject)
 */
public class TourSchedule {

    public static final String STATUS_PENDING          = "PENDING";
    public static final String STATUS_CONFIRMED        = "CONFIRMED";
    public static final String STATUS_REJECTED         = "REJECTED";
    public static final String STATUS_CHANGE_REQUESTED = "CHANGE_REQUESTED";
    public static final String STATUS_CHANGE_ACCEPTED  = "CHANGE_ACCEPTED";
    public static final String STATUS_CHANGE_REJECTED  = "CHANGE_REJECTED";
    public static final String STATUS_CANCEL_REQUESTED = "CANCEL_REQUESTED";

    // ── Core fields ────────────────────────────────────────────────────────
    private int           id;
    private LocalDate     scheduleDate;
    private LocalTime     startTime;
    private LocalTime     endTime;
    private int           maxParticipants = 10;
    private String        meetingPoint;          // ← physical meeting location
    private String        status          = STATUS_PENDING;

    // ── Relations ──────────────────────────────────────────────────────────
    private int   tourId;
    private int   guideId;
    private Tour  tour;
    private Guide guide;

    // ── Proposed change (guide fills when status = CHANGE_REQUESTED) ───────
    private LocalDate proposedDate;
    private LocalTime proposedStartTime;
    private LocalTime proposedEndTime;

    // ── Notes ──────────────────────────────────────────────────────────────
    private String guideNotes;
    private String adminNotes;

    // ── Timestamps ─────────────────────────────────────────────────────────
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ── Constructors ───────────────────────────────────────────────────────
    public TourSchedule() {}

    public TourSchedule(int tourId, int guideId,
                        LocalDate scheduleDate,
                        LocalTime startTime, LocalTime endTime,
                        int maxParticipants) {
        this.tourId          = tourId;
        this.guideId         = guideId;
        this.scheduleDate    = scheduleDate;
        this.startTime       = startTime;
        this.endTime         = endTime;
        this.maxParticipants = maxParticipants;
    }

    // ── Status helpers ─────────────────────────────────────────────────────
    public boolean isPending()         { return STATUS_PENDING.equals(status); }
    public boolean isConfirmed()       { return STATUS_CONFIRMED.equals(status); }
    public boolean isRejected()        { return STATUS_REJECTED.equals(status); }
    public boolean isChangeRequested() { return STATUS_CHANGE_REQUESTED.equals(status); }
    public boolean isCancelRequested() { return STATUS_CANCEL_REQUESTED.equals(status); }

    /** True when admin must take action (rejected or change pending) */
    public boolean needsAdminAction() {
        return STATUS_REJECTED.equals(status) || STATUS_CHANGE_REQUESTED.equals(status) || STATUS_CANCEL_REQUESTED.equals(status);
    }

    /** True when guide should act (pending assignment or change was refused) */
    public boolean needsGuideAction() {
        return STATUS_PENDING.equals(status) || STATUS_CHANGE_REJECTED.equals(status);
    }

    /** Emoji + text label for UI tables */
    public String getStatusLabel() {
        switch (status) {
            case STATUS_PENDING:          return "⏳ Pending";
            case STATUS_CONFIRMED:        return "✅ Confirmed";
            case STATUS_REJECTED:         return "❌ Rejected";
            case STATUS_CHANGE_REQUESTED: return "🔁 Change Request";
            case STATUS_CHANGE_ACCEPTED:  return "✅ Change Accepted";
            case STATUS_CHANGE_REJECTED:  return "🔄 Change Refused";
            case STATUS_CANCEL_REQUESTED: return "🚫 Cancel Requested";
            default: return status;
        }
    }

    /** Short human-readable summary for dialogs */
    public String getSummary() {
        String t = tour != null ? tour.getTitle() : "Tour #" + tourId;
        String d = scheduleDate != null ? scheduleDate.toString() : "?";
        String g = guide != null ? guide.getFullName() : "Guide #" + guideId;
        return t + "  •  " + d + "  •  " + g;
    }

    // ── Getters & Setters ──────────────────────────────────────────────────
    public int       getId()                     { return id; }
    public void      setId(int id)               { this.id = id; }

    public LocalDate getScheduleDate()           { return scheduleDate; }
    public void      setScheduleDate(LocalDate v){ this.scheduleDate = v; }

    public LocalTime getStartTime()              { return startTime; }
    public void      setStartTime(LocalTime v)   { this.startTime = v; }

    public LocalTime getEndTime()                { return endTime; }
    public void      setEndTime(LocalTime v)     { this.endTime = v; }

    public int       getMaxParticipants()        { return maxParticipants; }
    public void      setMaxParticipants(int v)   { this.maxParticipants = v; }

    public String    getMeetingPoint()           { return meetingPoint; }
    public void      setMeetingPoint(String v)   { this.meetingPoint = v; }

    public String    getStatus()                 { return status; }
    public void      setStatus(String v)         { this.status = v; }

    public int       getTourId()                 { return tourId; }
    public void      setTourId(int v)            { this.tourId = v; }

    public int       getGuideId()                { return guideId; }
    public void      setGuideId(int v)           { this.guideId = v; }

    public Tour      getTour()                   { return tour; }
    public void      setTour(Tour v)             { this.tour = v; if (v != null) tourId = v.getId(); }

    public Guide     getGuide()                  { return guide; }
    public void      setGuide(Guide v)           { this.guide = v; if (v != null) guideId = v.getId(); }

    public LocalDate getProposedDate()           { return proposedDate; }
    public void      setProposedDate(LocalDate v){ this.proposedDate = v; }

    public LocalTime getProposedStartTime()              { return proposedStartTime; }
    public void      setProposedStartTime(LocalTime v)   { this.proposedStartTime = v; }

    public LocalTime getProposedEndTime()                { return proposedEndTime; }
    public void      setProposedEndTime(LocalTime v)     { this.proposedEndTime = v; }

    public String    getGuideNotes()             { return guideNotes; }
    public void      setGuideNotes(String v)     { this.guideNotes = v; }

    public String    getAdminNotes()             { return adminNotes; }
    public void      setAdminNotes(String v)     { this.adminNotes = v; }

    public LocalDateTime getCreatedAt()                  { return createdAt; }
    public void          setCreatedAt(LocalDateTime v)   { this.createdAt = v; }

    public LocalDateTime getUpdatedAt()                  { return updatedAt; }
    public void          setUpdatedAt(LocalDateTime v)   { this.updatedAt = v; }
}
