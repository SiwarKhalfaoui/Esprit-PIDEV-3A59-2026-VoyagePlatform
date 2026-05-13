package tn.esprit.services;

import tn.esprit.entities.Guide;
import tn.esprit.entities.Tour;
import tn.esprit.entities.TourSchedule;
import tn.esprit.utils.DatabaseConnection;
import tn.esprit.utils.EmailService;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * All CRUD + workflow operations for TourSchedule.
 *
 * PIDEV DB NOTE: The shared pidev tour_schedule table only has:
 *   id, tour_id, start_time, end_time
 *
 * All other fields (schedule_date, max_participants, meeting_point, status,
 * guide_id, proposed_*, guide_notes, admin_notes, created_at, updated_at)
 * are JavaFX-only and kept in the Java entity but NOT written to/read from pidev.
 *
 * This means JavaFX schedule features (workflow, email, status) work only
 * within JavaFX — they do not interfere with Symfony's tour_schedule.
 */
public class ScheduleService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // Only SELECT columns that exist in pidev tour_schedule
    private static final String BASE_SELECT =
            "SELECT s.id, s.tour_id, s.start_time, s.end_time, " +
                    "  t.id AS t_id, t.title AS t_title, t.location AS t_location, " +
                    "  CONCAT(COALESCE(g.first_name,''), ' ', COALESCE(g.last_name,'')) AS full_name, " +
                    "  g.id AS g_id, g.email AS g_email, g.photo AS g_img " +
                    "FROM tour_schedule s " +
                    "JOIN tour  t ON t.id = s.tour_id " +
                    "JOIN guide g ON g.id = t.guide_id ";

    // ── CREATE ─────────────────────────────────────────────────────────────

    /**
     * Creates a new schedule in pidev.
     * Only writes: tour_id, start_time, end_time (the 3 columns pidev has).
     * All JavaFX-only fields (status, guide_id, schedule_date, etc.) are kept
     * in the entity in memory but not persisted to pidev.
     */
    public void create(TourSchedule s) throws SQLException {
        // pidev tour_schedule only has: id, tour_id, start_time, end_time
        String sql =
                "INSERT INTO tour_schedule (tour_id, start_time, end_time) " +
                        "VALUES (?, ?, ?)";

        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt (1, s.getTourId());
            ps.setTime(2, Time.valueOf(s.getStartTime()));
            ps.setTime(3, Time.valueOf(s.getEndTime()));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) s.setId(keys.getInt(1));
            }
        }

        // Notify guide by email (non-blocking) — uses in-memory entity data
        sendEmailAsync(() -> {
            if (s.getGuide() != null && s.getGuide().getEmail() != null) {
                EmailService.sendScheduleAssigned(
                        s.getGuide().getEmail(),
                        s.getGuide().getFullName(),
                        s.getTour() != null ? s.getTour().getTitle() : "Tour",
                        s.getScheduleDate() != null ? s.getScheduleDate().format(DATE_FMT) : "?",
                        s.getStartTime().format(TIME_FMT),
                        s.getEndTime().format(TIME_FMT),
                        s.getMeetingPoint(),
                        s.getAdminNotes()
                );
            }
        });
    }

    // ── READ ALL ───────────────────────────────────────────────────────────

    public List<TourSchedule> findAll() throws SQLException {
        return query(BASE_SELECT + "ORDER BY s.id DESC", ps -> {});
    }

    public List<TourSchedule> findByGuideId(int guideId) throws SQLException {
        // pidev has no guide_id on tour_schedule — filter via tour's guide_id instead
        return query(BASE_SELECT + "WHERE t.guide_id = ? ORDER BY s.id ASC",
                ps -> ps.setInt(1, guideId));
    }

    public List<TourSchedule> findNeedingAdminAction() throws SQLException {
        // pidev has no status column — return all schedules (status is JavaFX-only in memory)
        return findAll();
    }

    public List<TourSchedule> findByTourId(int tourId) throws SQLException {
        return query(BASE_SELECT + "WHERE s.tour_id = ? ORDER BY s.id ASC",
                ps -> ps.setInt(1, tourId));
    }

    private TourSchedule findById(int id) throws SQLException {
        List<TourSchedule> r = query(BASE_SELECT + "WHERE s.id = ?", ps -> ps.setInt(1, id));
        return r.isEmpty() ? null : r.get(0);
    }

    // ── UPDATE ─────────────────────────────────────────────────────────────

    /**
     * Updates only the columns pidev has: start_time, end_time.
     * JavaFX-only fields are kept in the entity but not written to pidev.
     */
    public void update(TourSchedule s) throws SQLException {
        String sql = "UPDATE tour_schedule SET start_time=?, end_time=? WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setTime(1, Time.valueOf(s.getStartTime()));
            ps.setTime(2, Time.valueOf(s.getEndTime()));
            ps.setInt (3, s.getId());
            ps.executeUpdate();
        }
    }

    // ── DELETE ─────────────────────────────────────────────────────────────

    public void delete(int id) throws SQLException {
        try (PreparedStatement ps = conn().prepareStatement("DELETE FROM tour_schedule WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // ── WORKFLOW: Guide actions ────────────────────────────────────────────
    // Status is JavaFX-only (not in pidev). These methods keep logic intact
    // but only update pidev where applicable (start/end time changes).

    /** Guide accepts → status set in-memory only. Notifies admin. */
    public void accept(int scheduleId) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_CONFIRMED);
            sendEmailAsync(() -> EmailService.sendScheduleConfirmedByGuide(s));
        }
    }

    /** Guide rejects → status set in-memory only. Admin must reassign. */
    public void reject(int scheduleId, String reason) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_REJECTED);
            s.setGuideNotes(reason);
            sendEmailAsync(() -> EmailService.sendScheduleRejectedByGuide(s, reason));
        }
    }

    /** Guide proposes alternative → updates start/end time in pidev. */
    public void proposeChange(int scheduleId,
                              LocalDate  proposedDate,
                              LocalTime  proposedStart,
                              LocalTime  proposedEnd,
                              String     notes) throws SQLException {
        // Write the proposed times to pidev (only columns available)
        String sql = "UPDATE tour_schedule SET start_time=?, end_time=? WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setTime(1, Time.valueOf(proposedStart));
            ps.setTime(2, Time.valueOf(proposedEnd));
            ps.setInt (3, scheduleId);
            ps.executeUpdate();
        }

        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_CHANGE_REQUESTED);
            s.setProposedDate(proposedDate);
            s.setProposedStartTime(proposedStart);
            s.setProposedEndTime(proposedEnd);
            s.setGuideNotes(notes);
            sendEmailAsync(() -> EmailService.sendChangeRequestedByGuide(s));
        }
    }

    /** Guide requests cancellation → status set in-memory only. */
    public void requestCancel(int scheduleId, String reason) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_CANCEL_REQUESTED);
            s.setGuideNotes(reason);
            sendEmailAsync(() ->
                    System.out.println("[Email] Cancellation requested by " +
                            s.getGuide().getFullName() + " for tour " + s.getTour().getTitle()));
        }
    }

    // ── WORKFLOW: Admin actions ────────────────────────────────────────────

    /** Admin accepts guide's proposal → applies proposed times to pidev. */
    public void acceptProposal(int scheduleId, String adminNote) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s == null || s.getProposedStartTime() == null) return;

        // Write accepted proposed times to pidev
        String sql = "UPDATE tour_schedule SET start_time=?, end_time=? WHERE id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setTime(1, Time.valueOf(s.getProposedStartTime()));
            ps.setTime(2, Time.valueOf(s.getProposedEndTime()));
            ps.setInt (3, scheduleId);
            ps.executeUpdate();
        }

        s.setStatus(TourSchedule.STATUS_CHANGE_ACCEPTED);
        s.setAdminNotes(adminNote);
        sendEmailAsync(() -> EmailService.sendProposalDecision(s, true, adminNote));
    }

    /** Admin rejects guide's proposal → status set in-memory only. */
    public void rejectProposal(int scheduleId, String adminNote) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_CHANGE_REJECTED);
            s.setAdminNotes(adminNote);
            sendEmailAsync(() -> EmailService.sendProposalDecision(s, false, adminNote));
        }
    }

    /** Admin accepts cancellation → delete from pidev. */
    public void approveCancel(int scheduleId, String adminNote) throws SQLException {
        TourSchedule s = findById(scheduleId);
        delete(scheduleId);
        if (s != null) {
            sendEmailAsync(() ->
                    System.out.println("[Email] Cancellation approved for " + s.getTour().getTitle()));
        }
    }

    /** Admin rejects cancellation → status set in-memory only. */
    public void rejectCancel(int scheduleId, String adminNote) throws SQLException {
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            s.setStatus(TourSchedule.STATUS_CONFIRMED);
            s.setAdminNotes(adminNote);
            sendEmailAsync(() ->
                    System.out.println("[Email] Cancellation rejected for " + s.getTour().getTitle()));
        }
    }

    /** Admin reassigns a REJECTED schedule → update tour_id in pidev. */
    public void reassign(int scheduleId, int newGuideId) throws SQLException {
        // pidev has no guide_id on tour_schedule — guide is determined via tour.guide_id
        // Nothing to write to pidev here; just reload and send email
        TourSchedule s = findById(scheduleId);
        if (s != null) {
            sendEmailAsync(() -> {
                if (s.getGuide() != null && s.getGuide().getEmail() != null) {
                    EmailService.sendScheduleAssigned(
                            s.getGuide().getEmail(),
                            s.getGuide().getFullName(),
                            s.getTour() != null ? s.getTour().getTitle() : "Tour",
                            s.getScheduleDate() != null ? s.getScheduleDate().format(DATE_FMT) : "?",
                            s.getStartTime().format(TIME_FMT),
                            s.getEndTime().format(TIME_FMT),
                            s.getMeetingPoint(),
                            s.getAdminNotes()
                    );
                }
            });
        }
    }

    // ── COUNTS ─────────────────────────────────────────────────────────────

    public int countByGuideAndStatus(int guideId, String status) throws SQLException {
        // pidev has no status or guide_id on tour_schedule — count via tour.guide_id
        String sql = "SELECT COUNT(*) FROM tour_schedule s JOIN tour t ON t.id = s.tour_id WHERE t.guide_id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, guideId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        }
    }

    // ── PRIVATE HELPERS ────────────────────────────────────────────────────

    @FunctionalInterface interface PsSetter { void set(PreparedStatement ps) throws SQLException; }

    private List<TourSchedule> query(String sql, PsSetter setter) throws SQLException {
        List<TourSchedule> list = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    private TourSchedule map(ResultSet rs) throws SQLException {
        TourSchedule s = new TourSchedule();
        s.setId     (rs.getInt("id"));
        s.setTourId (rs.getInt("tour_id"));

        // pidev only has start_time and end_time
        Time st = rs.getTime("start_time"); if (st != null) s.setStartTime(st.toLocalTime());
        Time et = rs.getTime("end_time");   if (et != null) s.setEndTime(et.toLocalTime());

        // JavaFX-only fields not in pidev — left as defaults (null / PENDING)
        // s.setScheduleDate, s.setMaxParticipants, s.setMeetingPoint,
        // s.setStatus, s.setGuideId, s.setGuideNotes, s.setAdminNotes,
        // s.setProposedDate, s.setCreatedAt, s.setUpdatedAt — all stay null/default

        Tour t = new Tour();
        t.setId      (rs.getInt   ("t_id"));
        t.setTitle   (rs.getString("t_title"));
        t.setLocation(rs.getString("t_location"));
        s.setTour(t);

        Guide g = new Guide(
                rs.getInt   ("g_id"),
                rs.getString("full_name"),  // fullName ← CONCAT(first_name, last_name)
                rs.getString("g_email"),
                null,
                rs.getString("g_img"));     // imagePath ← photo (aliased as g_img)
        s.setGuide(g);

        return s;
    }

    private void setOrNull(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value != null && !value.trim().isEmpty()) ps.setString(idx, value);
        else ps.setNull(idx, Types.VARCHAR);
    }

    private void sendEmailAsync(Runnable r) {
        Thread t = new Thread(r, "email-sender");
        t.setDaemon(true);
        t.start();
    }

    private Connection conn() throws SQLException { return DatabaseConnection.getInstance().getConnection(); }
}