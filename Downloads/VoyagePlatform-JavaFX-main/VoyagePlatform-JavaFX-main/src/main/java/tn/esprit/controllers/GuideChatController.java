package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import tn.esprit.entities.BookingTour;
import tn.esprit.entities.Guide;
import tn.esprit.services.BookingTourService;
import tn.esprit.utils.GuideSessionManager;

import java.awt.Desktop;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Guide's Messages & Chat view.
 *
 * - Lists all confirmed bookings
 * - Shows a Jitsi Meet room per booking (in embedded WebView)
 * - "Open in Browser" fallback button for WebRTC issues in WebView
 */
public class GuideChatController {

    @FXML private ListView<BookingTour>        listBookings;
    @FXML private Label                        lblRoomTitle;
    @FXML private Label                        lblRoomDesc;
    @FXML private Label                        lblMeetingLink;
    @FXML private WebView                      jitsiWebView;
    @FXML private VBox                         placeholderBox;
    @FXML private javafx.scene.layout.HBox     meetingBox;

    private final BookingTourService bookingService = new BookingTourService();
    private BookingTour currentBooking;

    private static final String JITSI_BASE = "https://meet.jit.si/";

    // ── Init ──────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        try {
            setupListView();
            loadConfirmedBookings();
            showPlaceholder(true);
        } catch (Exception e) {
            System.err.println("[GuideChatController] Init failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── ListView ──────────────────────────────────────────────────────────
    private void setupListView() {
        listBookings.setCellFactory(lv -> new ListCell<BookingTour>() {
            @Override protected void updateItem(BookingTour item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                VBox v = new VBox(3);
                Label title = new Label(item.getTourTitle());
                title.setStyle("-fx-font-weight:bold;-fx-text-fill:#101828;-fx-font-size:13;");
                Label trav = new Label("👤 " + item.getTravelerName());
                trav.setStyle("-fx-font-size:11;-fx-text-fill:#667085;");
                Label status = new Label(item.getStatus());
                status.setStyle("-fx-font-size:10;-fx-text-fill:#027A48;-fx-font-weight:bold;");
                v.getChildren().addAll(title, trav, status);
                v.setStyle("-fx-padding:6 10 6 10;");
                setGraphic(v);
            }
        });

        listBookings.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> { if (sel != null) handleSelectBooking(sel); });
    }

    private void loadConfirmedBookings() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        Task<List<BookingTour>> task = new Task<List<BookingTour>>() {
            @Override protected List<BookingTour> call() throws Exception {
                return bookingService.findByGuideId(guide.getId())
                        .stream()
                        .filter(b -> "confirmed".equalsIgnoreCase(b.getStatus()))
                        .collect(Collectors.toList());
            }
        };

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            ObservableList<BookingTour> data = FXCollections.observableArrayList(task.getValue());
            listBookings.setItems(data);
            if (data.isEmpty()) showPlaceholder(true);
        }));

        task.setOnFailed(e ->
                System.err.println("[Chat] Failed to load bookings: " + task.getException().getMessage()));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    // ── Select booking → show meeting room ────────────────────────────────
    private void handleSelectBooking(BookingTour booking) {
        currentBooking = booking;

        // ── FIX: always ensure meetingLink is a full https:// URL ──────────
        String meetingLink = booking.getMeetingLink();
        if (meetingLink == null || meetingLink.trim().isEmpty()) {
            // No link yet — generate one
            String uuid = UUID.randomUUID().toString().replace("-", "");
            meetingLink = JITSI_BASE + "TourApp_" + uuid;
            booking.setMeetingLink(meetingLink);
            booking.setMeetingUuid(uuid);
            final String linkToSave = meetingLink;
            final String uuidToSave = uuid;
            new Thread(() -> {
                try { bookingService.updateMeetingLink(booking.getId(), linkToSave, uuidToSave); }
                catch (Exception ex) { System.err.println("[Chat] updateMeetingLink: " + ex.getMessage()); }
            }, "meeting-link-saver").start();

        } else if (!meetingLink.startsWith("http")) {
            // DB stored only the UUID or room name — prepend base URL
            meetingLink = JITSI_BASE + (meetingLink.startsWith("TourApp_") ? "" : "TourApp_") + meetingLink;
            booking.setMeetingLink(meetingLink);
        }

        lblRoomTitle.setText(booking.getTourTitle());
        lblRoomDesc .setText("Meeting with " + booking.getTravelerName());
        lblMeetingLink.setText(meetingLink);

        showPlaceholder(false);
        loadJitsiInWebView(meetingLink, booking.getId());
    }

    /**
     * Loads Jitsi Meet inside the JavaFX WebView using the External API.
     * WebRTC is usually unsupported inside JavaFX WebView — the fallback
     * "Open in Browser" button is the reliable path.
     */
    private void loadJitsiInWebView(String jitsiUrl, int bookingId) {
        // Extract room name: "https://meet.jit.si/TourApp_abc123" → "TourApp_abc123"
        String room = jitsiUrl.startsWith(JITSI_BASE)
                ? jitsiUrl.substring(JITSI_BASE.length())
                : jitsiUrl;

        Guide guide = GuideSessionManager.getCurrentGuide();
        String displayName = guide != null ? guide.getFullName() : "Guide";

        String html =
                "<!DOCTYPE html><html><head>" +
                        "<meta charset='UTF-8'/>" +
                        "<style>" +
                        "*{margin:0;padding:0;box-sizing:border-box}" +
                        "body,html{width:100%;height:100%;overflow:hidden;background:#050505;font-family:sans-serif;}" +
                        "#meet{width:100%;height:100%;}" +
                        ".fallback{display:none;flex-direction:column;align-items:center;justify-content:center;" +
                        "height:100%;color:white;text-align:center;padding:20px;}" +
                        ".fallback h2{margin-bottom:10px;font-size:18px;}" +
                        ".fallback p{font-size:14px;color:#aaa;margin-bottom:20px;}" +
                        ".btn{background:#5B23FF;color:white;padding:12px 24px;border-radius:8px;" +
                        "text-decoration:none;font-weight:bold;cursor:pointer;}" +
                        "</style>" +
                        "<script src='https://meet.jit.si/external_api.js'></script>" +
                        "</head><body>" +
                        "<div id='meet'></div>" +
                        "<div id='fallback' class='fallback'>" +
                        "  <h2>⚠️ Browser Limitation</h2>" +
                        "  <p>The internal viewer doesn't support Video/Audio.<br/>" +
                        "  Please use your default browser for the best experience.</p>" +
                        "  <a class='btn' onclick='window.location.href=\"jitsi-open-browser:\"'>Launch System Browser</a>" +
                        "</div>" +
                        "<script>" +
                        "const isJavaFX  = navigator.userAgent.indexOf('JavaFX') > -1;" +
                        "const hasWebRTC = !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia);" +
                        "function loadJitsi() {" +
                        "  document.getElementById('fallback').style.display='none';" +
                        "  document.getElementById('meet').style.display='block';" +
                        "  const options = {" +
                        "    roomName: '" + room.replace("'", "\\'") + "'," +
                        "    width:'100%',height:'100%'," +
                        "    parentNode: document.querySelector('#meet')," +
                        "    userInfo: { displayName: '" + displayName.replace("'", "\\'") + "' }," +
                        "    configOverwrite: { startWithAudioMuted:false,startWithVideoMuted:false," +
                        "      disableDeepLinking:true,prejoinPageEnabled:false }," +
                        "    interfaceConfigOverwrite: { SHOW_JITSI_WATERMARK:false," +
                        "      TOOLBAR_BUTTONS:['microphone','camera','hangup','chat','tileview'] }" +
                        "  };" +
                        "  const api = new JitsiMeetExternalAPI('meet.jit.si', options);" +
                        "  api.addEventListener('videoConferenceLeft', function(){ api.dispose(); });" +
                        "}" +
                        "if (isJavaFX || !hasWebRTC) {" +
                        "  document.getElementById('meet').style.display='none';" +
                        "  document.getElementById('fallback').style.display='flex';" +
                        "} else { loadJitsi(); }" +
                        "</script></body></html>";

        if (jitsiWebView != null) {
            jitsiWebView.getEngine().loadContent(html);

            // Intercept our custom scheme triggered by the fallback button
            jitsiWebView.getEngine().locationProperty().addListener((obs, old, nv) -> {
                if (nv != null && nv.contains("jitsi-open-browser:")) {
                    Platform.runLater(this::handleOpenInBrowser);
                }
            });
        }
    }

    // ── Buttons ───────────────────────────────────────────────────────────

    @FXML
    private void handleOpenInBrowser() {
        if (currentBooking == null) return;

        String link = currentBooking.getMeetingLink();

        // ── FIX: guard — ensure it's a proper URL before passing to Desktop ──
        if (link == null || link.trim().isEmpty()) {
            System.err.println("[Chat] No meeting link available.");
            return;
        }
        if (!link.startsWith("http://") && !link.startsWith("https://")) {
            // Still just a UUID/room name — reconstruct the full URL
            link = JITSI_BASE + (link.startsWith("TourApp_") ? "" : "TourApp_") + link;
        }

        try {
            final String finalLink = link;
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(finalLink));
            } else {
                // Linux fallback
                new ProcessBuilder("xdg-open", finalLink).start();
            }
        } catch (Exception e) {
            System.err.println("[Chat] Could not open browser: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        loadConfirmedBookings();
    }

    @FXML
    private void handleReloadMeeting() {
        if (currentBooking != null && jitsiWebView != null && jitsiWebView.isVisible()) {
            loadJitsiInWebView(currentBooking.getMeetingLink(), currentBooking.getId());
        }
    }

    // ── UI state ──────────────────────────────────────────────────────────
    private void showPlaceholder(boolean show) {
        if (placeholderBox != null) { placeholderBox.setVisible(show);  placeholderBox.setManaged(show);  }
        if (meetingBox     != null) { meetingBox    .setVisible(!show); meetingBox    .setManaged(!show); }
    }
}