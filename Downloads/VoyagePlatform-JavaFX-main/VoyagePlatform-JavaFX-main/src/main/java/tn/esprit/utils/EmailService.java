package tn.esprit.utils;

import tn.esprit.entities.TourSchedule;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;

/**
 * Centralised email sender.
 * Configure SMTP via the four constants below (or load from a config file).
 *
 * Dependencies (add to pom.xml):
 *   <dependency>
 *     <groupId>com.sun.mail</groupId>
 *     <artifactId>javax.mail</artifactId>
 *     <version>1.6.2</version>
 *   </dependency>
 */
public class EmailService {

    // ── SMTP config ────────────────────────────────────────────────────────
    // Replace with real credentials or load from a .properties file
    private static final String SMTP_HOST = System.getenv().getOrDefault("SMTP_HOST", "smtp.gmail.com");
    private static final String SMTP_PORT = System.getenv().getOrDefault("SMTP_PORT", "587");
    private static final String SMTP_USER = System.getenv().getOrDefault("SMTP_USER", "mariemmadeni25@gmail.com");
    private static final String SMTP_PASS = System.getenv().getOrDefault("SMTP_PASS", "rdix eejr lkbp yleq");
    private static final String FROM_NAME = "TourApp";
    /** Base URL of your Symfony front-end — used in meeting link emails */
    private static final String APP_BASE_URL = System.getenv().getOrDefault("APP_BASE_URL", "http://localhost:8000");
    
    public static String getJitsiLink(String tourTitle, String tourDate, String meetingUuid) {
        String safeTitle = tourTitle.replaceAll("[^a-zA-Z0-9]", "");
        String safeDate  = tourDate.replaceAll("[^0-9]", "");
        String shortId   = (meetingUuid != null && meetingUuid.length() > 8) ? meetingUuid.substring(0, 8) : meetingUuid;
        return "https://meet.jit.si/TourApp_" + safeTitle + "_" + safeDate + "_" + shortId;
    }

    // ── Public API ─────────────────────────────────────────────────────────

    /** Booking confirmation for traveler — includes Jitsi meeting link */
    public static boolean sendBookingConfirmation(String toEmail, String travelerName,
                                               String tourTitle, String tourDate,
                                               String location, double total,
                                               String meetingUuid) {
        String meetingLink = APP_BASE_URL + "/meeting/" + meetingUuid;
        String jitsiLink   = getJitsiLink(tourTitle, tourDate, meetingUuid);

        String html = html(
                "Booking Confirmed! 🎉",
                "<h2 style='color:#027A48;'>Your booking is confirmed! ✅</h2>" +
                        "<p>Hi <strong>" + esc(travelerName) + "</strong>,</p>" +
                        "<p>Great news! Your booking for <strong>" + esc(tourTitle) + "</strong> has been confirmed.</p>" +
                        "<h3 style='color:#344054;'>🧾 Receipt / Invoice</h3>" +
                        detailTable(
                                "Tour",     tourTitle,
                                "Date",     tourDate,
                                "Location", location,
                                "Total Paid", String.format("%.0f TND", total),
                                "Status", "PAID"
                        ) +
                        "<hr style='margin:24px 0;border:none;border-top:1px solid #E4E7EC;'/>" +
                        "<h3 style='color:#175CD3;'>📹 Your Video Meeting</h3>" +
                        "<p>When your guide is ready, you can join your private video call:</p>" +
                        bigButton(jitsiLink, "Join Video Meeting") +
                        "<p style='font-size:12px;color:#667085;'>Or copy this link: <a href='" + jitsiLink + "'>" + jitsiLink + "</a></p>" +
                        "<p style='font-size:12px;color:#667085;'>Your booking reference page: <a href='" + meetingLink + "'>" + meetingLink + "</a></p>"
        );

        return send(toEmail, "Booking Confirmed & Receipt — " + tourTitle, html);
    }

    /** Email to guide when booking is confirmed by admin */
    public static boolean sendGuideBookingNotification(String toEmail, String guideName,
                                                    String travelerName, String tourTitle,
                                                    String tourDate, String jitsiLink) {
        String html = html(
                "New Confirmed Booking",
                "<h2 style='color:#027A48;'>New confirmed booking! 📅</h2>" +
                        "<p>Hi <strong>" + esc(guideName) + "</strong>,</p>" +
                        "<p>You have a new confirmed booking for <strong>" + esc(tourTitle) + "</strong>.</p>" +
                        detailTable(
                                "Traveler", travelerName,
                                "Tour",     tourTitle,
                                "Date",     tourDate
                        ) +
                        "<h3 style='color:#175CD3;'>📹 Meeting Room</h3>" +
                        "<p>Your private video room with the traveler:</p>" +
                        bigButton(jitsiLink, "Open Meeting Room") +
                        "<p style='font-size:12px;color:#667085;'>Link: <a href='" + jitsiLink + "'>" + jitsiLink + "</a></p>"
        );
        return send(toEmail, "New Booking — " + tourTitle, html);
    }

    /** Admin assigns guide to a schedule → guide gets notified */
    public static boolean sendScheduleAssigned(String toEmail, String guideName,
                                            String tourTitle, String date,
                                            String startTime, String endTime,
                                            String meetingPoint, String adminNotes) {
        String html = html(
                "Schedule Assignment",
                "<h2 style='color:#175CD3;'>New schedule assigned to you 📋</h2>" +
                        "<p>Hi <strong>" + esc(guideName) + "</strong>,</p>" +
                        "<p>You have been assigned to guide a tour. Please log in to confirm or respond.</p>" +
                        detailTable(
                                "Tour",          tourTitle,
                                "Date",          date,
                                "Time",          startTime + " → " + endTime,
                                "Meeting Point", meetingPoint != null ? meetingPoint : "TBD",
                                "Notes",         adminNotes  != null ? adminNotes   : "—"
                        ) +
                        "<p>Please <strong>Accept, Reject, or Propose a Change</strong> in your Guide Portal.</p>" +
                        bigButton(APP_BASE_URL + "/guide/availability", "Go to My Availability")
        );
        return send(toEmail, "Schedule Assignment — " + tourTitle, html);
    }

    /** Admin gets notified when guide confirms a schedule */
    public static void sendScheduleConfirmedByGuide(TourSchedule s) {
        // In a real app you'd look up the admin email from config/DB
        String adminEmail = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@tourapp.com");
        String html = html(
                "Schedule Confirmed",
                "<h2 style='color:#027A48;'>Guide confirmed a schedule ✅</h2>" +
                        detailTable(
                                "Tour",  s.getTour()  != null ? s.getTour().getTitle()        : "—",
                                "Guide", s.getGuide() != null ? s.getGuide().getFullName()    : "—",
                                "Date",  s.getScheduleDate() != null ? s.getScheduleDate().toString() : "—"
                        )
        );
        send(adminEmail, "Schedule Confirmed", html);
    }

    /** Admin gets notified when guide rejects a schedule */
    public static void sendScheduleRejectedByGuide(TourSchedule s, String reason) {
        String adminEmail = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@tourapp.com");
        String html = html(
                "Schedule Rejected",
                "<h2 style='color:#B42318;'>Guide rejected a schedule ❌</h2>" +
                        "<p><strong>Reason:</strong> " + esc(reason) + "</p>" +
                        detailTable(
                                "Tour",  s.getTour()  != null ? s.getTour().getTitle()     : "—",
                                "Guide", s.getGuide() != null ? s.getGuide().getFullName() : "—",
                                "Date",  s.getScheduleDate() != null ? s.getScheduleDate().toString() : "—"
                        ) +
                        "<p>Please reassign this schedule in the Admin Panel.</p>"
        );
        send(adminEmail, "⚠️ Schedule Rejected — Action Required", html);
    }

    /** Admin gets notified when guide proposes a change */
    public static void sendChangeRequestedByGuide(TourSchedule s) {
        String adminEmail = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@tourapp.com");
        String proposed = s.getProposedDate() != null
                ? s.getProposedDate() + " " + s.getProposedStartTime() + "→" + s.getProposedEndTime()
                : "—";
        String html = html(
                "Change Request",
                "<h2 style='color:#175CD3;'>Guide proposed a change 🔁</h2>" +
                        detailTable(
                                "Tour",     s.getTour()  != null ? s.getTour().getTitle()     : "—",
                                "Guide",    s.getGuide() != null ? s.getGuide().getFullName() : "—",
                                "Proposed", proposed,
                                "Notes",    s.getGuideNotes() != null ? s.getGuideNotes() : "—"
                        ) +
                        "<p>Please accept or reject this change in the Admin Panel.</p>"
        );
        send(adminEmail, "🔁 Change Request — Action Required", html);
    }

    /** Guide gets notified of admin's decision on their proposal */
    public static boolean sendProposalDecision(TourSchedule s, boolean accepted, String adminNote) {
        if (s.getGuide() == null || s.getGuide().getEmail() == null) return false;
        String status = accepted ? "✅ Accepted" : "❌ Rejected";
        String color  = accepted ? "#027A48"     : "#B42318";
        String html = html(
                "Proposal " + (accepted ? "Accepted" : "Rejected"),
                "<h2 style='color:" + color + ";'>Your change proposal was " + status + "</h2>" +
                        "<p>Hi <strong>" + esc(s.getGuide().getFullName()) + "</strong>,</p>" +
                        (adminNote != null && !adminNote.trim().isEmpty()
                                ? "<p><strong>Admin note:</strong> " + esc(adminNote) + "</p>" : "") +
                        detailTable(
                                "Tour", s.getTour() != null ? s.getTour().getTitle() : "—",
                                "Date", s.getScheduleDate() != null ? s.getScheduleDate().toString() : "—"
                        ) +
                        (accepted
                                ? "<p>The schedule has been updated to your proposed time.</p>"
                                : "<p>The original schedule is kept. Please accept or propose another change in your portal.</p>")
        );
        return send(s.getGuide().getEmail(),
                (accepted ? "Proposal Accepted" : "Proposal Rejected") + " — " +
                        (s.getTour() != null ? s.getTour().getTitle() : "Tour"),
                html);
    }

    /** Welcome email for new guide with credentials */
    public static boolean sendGuideCredentials(String toEmail, String guideName, String password) {
        String html = html(
                "Welcome to TourApp!",
                "<h2 style='color:#175CD3;'>Welcome to the team, " + esc(guideName) + "! 🌍</h2>" +
                "<p>Your guide account has been created. Here are your login credentials:</p>" +
                detailTable(
                        "Username / Email", toEmail,
                        "Initial Password", password
                ) +
                "<p>Please log in and change your password as soon as possible.</p>" +
                bigButton(APP_BASE_URL + "/guide/login", "Go to Guide Portal")
        );
        return send(toEmail, "Welcome to TourApp — Your Guide Credentials", html);
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private static boolean send(String to, String subject, String htmlBody) {
        // Port 587 (STARTTLS) is often blocked by corporate/campus networks.
        // Try SSL/465 first — if that fails, fall back to STARTTLS/587.
        return sendWith(to, subject, htmlBody, true)
                || sendWith(to, subject, htmlBody, false);
    }

    /**
     * @param useSsl  false → STARTTLS/587,  true → SSL/465 fallback
     */
    private static boolean sendWith(String to, String subject, String htmlBody, boolean useSsl) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.auth",               "true");
            // Hard timeouts so we fail fast instead of blocking forever
            props.put("mail.smtp.connectiontimeout",  "10000"); // 10 s connect
            props.put("mail.smtp.timeout",            "10000"); // 10 s read
            props.put("mail.smtp.writetimeout",       "10000"); // 10 s write
            props.put("mail.smtp.host",               SMTP_HOST);

            if (useSsl) {
                // Port 465 — direct SSL (works on networks that block 587)
                props.put("mail.smtp.port",             "465");
                props.put("mail.smtp.ssl.enable",       "true");
                props.put("mail.smtp.starttls.enable",  "false");
                props.put("mail.smtp.ssl.protocols",    "TLSv1.2 TLSv1.3");
            } else {
                // Port 587 — STARTTLS (standard)
                props.put("mail.smtp.port",             SMTP_PORT);
                props.put("mail.smtp.starttls.enable",  "true");
                props.put("mail.smtp.starttls.required","true");
                props.put("mail.smtp.ssl.protocols",    "TLSv1.2 TLSv1.3");
            }

            Session session = Session.getInstance(props, new Authenticator() {
                @Override protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(SMTP_USER, SMTP_PASS);
                }
            });

            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(SMTP_USER, FROM_NAME));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            msg.setSubject(subject, "UTF-8");
            msg.setContent(htmlBody, "text/html; charset=UTF-8");
            Transport.send(msg);
            System.out.println("[EmailService] ✅ Sent to " + to
                    + " via port " + (useSsl ? "465/SSL" : SMTP_PORT + "/STARTTLS")
                    + " — " + subject);
            return true;
        } catch (Exception e) {
            System.err.println("[EmailService] ❌ Failed ("
                    + (useSsl ? "465/SSL" : SMTP_PORT + "/STARTTLS")
                    + ") to " + to + ": " + e.getMessage());
            return false;
        }
    }

    /** Wrap content in a nice HTML shell */
    private static String html(String title, String body) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'/></head><body " +
                "style='margin:0;padding:0;background:#F4F6F8;font-family:Segoe UI,Arial,sans-serif;'>" +
                "<table width='100%' cellpadding='0' cellspacing='0' style='background:#F4F6F8;padding:32px 0;'>" +
                "<tr><td align='center'>" +
                "<table width='600' cellpadding='0' cellspacing='0' " +
                "style='background:white;border-radius:12px;overflow:hidden;" +
                "border:1px solid #E4E7EC;'>" +
                // header
                "<tr><td style='background:linear-gradient(135deg,#4f46e5,#7c3aed);padding:24px 32px;'>" +
                "<span style='color:white;font-size:22px;font-weight:bold;'>🌍 TourApp</span>" +
                "</td></tr>" +
                // body
                "<tr><td style='padding:32px;color:#101828;font-size:14px;line-height:1.7;'>" +
                body +
                "</td></tr>" +
                // footer
                "<tr><td style='padding:20px 32px;background:#F9FAFB;border-top:1px solid #E4E7EC;" +
                "font-size:12px;color:#98A2B3;'>© TourApp — You received this because of activity on your account.</td></tr>" +
                "</table></td></tr></table></body></html>";
    }

    /** Renders a 2-column detail table from alternating key/value varargs */
    private static String detailTable(String... kvPairs) {
        StringBuilder sb = new StringBuilder(
                "<table style='width:100%;border-collapse:collapse;margin:16px 0;'>");
        for (int i = 0; i + 1 < kvPairs.length; i += 2) {
            sb.append("<tr>" +
                            "<td style='padding:8px 12px;background:#F9FAFB;border:1px solid #E4E7EC;" +
                            "font-weight:bold;width:160px;color:#344054;'>").append(esc(kvPairs[i])).append("</td>" +
                            "<td style='padding:8px 12px;border:1px solid #E4E7EC;color:#101828;'>")
                    .append(esc(kvPairs[i + 1])).append("</td></tr>");
        }
        return sb.append("</table>").toString();
    }
    /** Send password reset link to a user */
    public static boolean sendResetPasswordEmail(String toEmail, String resetLink) {
        String html = html(
                "Password Reset Request",
                "<h2 style='color:#175CD3;'>Forgot your password? 🔑</h2>" +
                        "<p>Hi,</p>" +
                        "<p>We received a request to reset your password. Click the button below to choose a new one:</p>" +
                        bigButton(resetLink, "Reset My Password") +
                        "<p style='font-size:12px;color:#667085;'>Or copy this link: <a href='" + esc(resetLink) + "'>" + esc(resetLink) + "</a></p>" +
                        "<p style='font-size:13px;color:#667085;'>If you didn't request this, you can safely ignore this email.</p>"
        );
        return send(toEmail, "Password Reset — TourApp", html);
    }

    private static String bigButton(String url, String label) {
        return "<p style='text-align:center;margin:24px 0;'>" +
                "<a href='" + url + "' style='display:inline-block;padding:14px 32px;" +
                "background:#4f46e5;color:white;border-radius:8px;text-decoration:none;" +
                "font-weight:bold;font-size:15px;'>" + label + "</a></p>";
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
