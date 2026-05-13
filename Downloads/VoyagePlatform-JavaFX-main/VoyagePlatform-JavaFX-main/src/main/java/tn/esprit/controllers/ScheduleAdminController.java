package tn.esprit.controllers;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import tn.esprit.entities.Guide;
import tn.esprit.entities.Tour;
import tn.esprit.entities.TourSchedule;
import tn.esprit.services.ScheduleService;
import tn.esprit.services.TourService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class ScheduleAdminController {

    // ── Stat labels ────────────────────────────────────────────────────────
    @FXML private Label lblStatRejected;
    @FXML private Label lblStatChangeReq;
    @FXML private Label lblStatConfirmed;
    @FXML private Label lblStatTotal;

    // ── Table ──────────────────────────────────────────────────────────────
    @FXML private TableView<TourSchedule>           tableSchedules;
    @FXML private TableColumn<TourSchedule, String> colTour;
    @FXML private TableColumn<TourSchedule, String> colGuide;
    @FXML private TableColumn<TourSchedule, String> colDate;
    @FXML private TableColumn<TourSchedule, String> colStart;
    @FXML private TableColumn<TourSchedule, String> colEnd;
    @FXML private TableColumn<TourSchedule, String> colStatus;
    @FXML private TableColumn<TourSchedule, String> colProposed;
    @FXML private TableColumn<TourSchedule, String> colNotes;

    // ── Filters ────────────────────────────────────────────────────────────
    @FXML private ComboBox<String> cbFilter;
    @FXML private TextField        tfSearch;
    @FXML private HBox             actionBar;

    // ── State ──────────────────────────────────────────────────────────────
    private final ScheduleService              schedSvc = new ScheduleService();
    private final TourService                  tourSvc  = new TourService();
    private final ObservableList<TourSchedule> data     = FXCollections.observableArrayList();
    private       FilteredList<TourSchedule>   filtered;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // ── Init ───────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        setupFilter();
        loadAsync();
        actionBar.setVisible(false);
        tableSchedules.getSelectionModel().selectedItemProperty().addListener(
                (obs, o, n) -> actionBar.setVisible(n != null));
    }

    // ── Table setup ────────────────────────────────────────────────────────
    private void setupTable() {
        colTour.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTour()  != null ? c.getValue().getTour().getTitle() : "—"));
        colGuide.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGuide() != null ? c.getValue().getGuide().getFullName() : "—"));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getScheduleDate() != null ? c.getValue().getScheduleDate().format(DATE_FMT) : "—"));
        colStart.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStartTime() != null ? c.getValue().getStartTime().format(TIME_FMT) : "—"));
        colEnd.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getEndTime() != null ? c.getValue().getEndTime().format(TIME_FMT) : "—"));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatusLabel()));

        // Proposed column: show only when change is pending
        colProposed.setCellValueFactory(c -> {
            TourSchedule s = c.getValue();
            if (!TourSchedule.STATUS_CHANGE_REQUESTED.equals(s.getStatus())
                    || s.getProposedDate() == null)
                return new SimpleStringProperty("—");
            return new SimpleStringProperty(
                    s.getProposedDate().format(DATE_FMT) + " " +
                            (s.getProposedStartTime() != null ? s.getProposedStartTime().format(TIME_FMT) : "") +
                            "→" +
                            (s.getProposedEndTime()   != null ? s.getProposedEndTime().format(TIME_FMT)   : ""));
        });

        colNotes.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGuideNotes() != null ? c.getValue().getGuideNotes() : ""));

        // Color status column
        colStatus.setCellFactory(col -> new TableCell<TourSchedule, String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                if      (item.contains("Confirmed")) setStyle("-fx-text-fill:#027A48;-fx-font-weight:bold;");
                else if (item.contains("Pending"))   setStyle("-fx-text-fill:#B54708;-fx-font-weight:bold;");
                else if (item.contains("Rejected"))  setStyle("-fx-text-fill:#B42318;-fx-font-weight:bold;");
                else if (item.contains("Change"))    setStyle("-fx-text-fill:#175CD3;-fx-font-weight:bold;");
                else if (item.contains("Cancel Requested")) setStyle("-fx-text-fill:#D92D20;-fx-font-weight:bold;");
                else                                  setStyle("-fx-text-fill:#667085;");
            }
        });

        // Highlight rows by status
        tableSchedules.setRowFactory(tv -> new TableRow<TourSchedule>() {
            @Override protected void updateItem(TourSchedule item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) { setStyle(""); return; }
                if      (TourSchedule.STATUS_CHANGE_REQUESTED.equals(item.getStatus()))
                    setStyle("-fx-background-color:#EFF8FF;");
                else if (TourSchedule.STATUS_REJECTED.equals(item.getStatus()))
                    setStyle("-fx-background-color:#FFF4F2;");
                else if (TourSchedule.STATUS_CANCEL_REQUESTED.equals(item.getStatus()))
                    setStyle("-fx-background-color:#FEF3F2;");
                else
                    setStyle("");
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        tableSchedules.setItems(filtered);
    }

    // ── Filter setup ───────────────────────────────────────────────────────
    private void setupFilter() {
        cbFilter.setItems(FXCollections.observableArrayList(
                "All", "⏳ Pending", "✅ Confirmed",
                "❌ Rejected", "🔁 Change Request",
                "✅ Change Accepted", "🔄 Change Refused",
                "🚫 Cancel Requested", "⚠️  Needs Action"));
        cbFilter.setValue("All");
        cbFilter.valueProperty().addListener((o, ov, nv) -> applyFilter());
        if (tfSearch != null) tfSearch.textProperty().addListener((o, ov, nv) -> applyFilter());
    }

    private void applyFilter() {
        String q = tfSearch != null ? tfSearch.getText().trim().toLowerCase() : "";
        String f = cbFilter.getValue();
        filtered.setPredicate(s -> {
            boolean matchStatus;
            switch (f) {
                case "⏳ Pending":         matchStatus = TourSchedule.STATUS_PENDING.equals(s.getStatus()); break;
                case "✅ Confirmed":       matchStatus = TourSchedule.STATUS_CONFIRMED.equals(s.getStatus()); break;
                case "❌ Rejected":        matchStatus = TourSchedule.STATUS_REJECTED.equals(s.getStatus()); break;
                case "🔁 Change Request":  matchStatus = TourSchedule.STATUS_CHANGE_REQUESTED.equals(s.getStatus()); break;
                case "✅ Change Accepted": matchStatus = TourSchedule.STATUS_CHANGE_ACCEPTED.equals(s.getStatus()); break;
                case "🔄 Change Refused":  matchStatus = TourSchedule.STATUS_CHANGE_REJECTED.equals(s.getStatus()); break;
                case "🚫 Cancel Requested": matchStatus = TourSchedule.STATUS_CANCEL_REQUESTED.equals(s.getStatus()); break;
                case "⚠️  Needs Action":  matchStatus = s.needsAdminAction(); break;
                default:                  matchStatus = true; break;
            }
            boolean matchSearch = q.trim().isEmpty()
                    || (s.getTour()  != null && s.getTour().getTitle().toLowerCase().contains(q))
                    || (s.getGuide() != null && s.getGuide().getFullName().toLowerCase().contains(q));
            return matchStatus && matchSearch;
        });
    }

    // ── Load data async ────────────────────────────────────────────────────
    private void loadAsync() {
        Task<Void> task = new Task<Void>() {
            List<TourSchedule> list;
            int rejected, changeReq, confirmed;

            @Override protected Void call() throws Exception {
                list      = schedSvc.findAll();
                rejected  = (int) list.stream().filter(s -> TourSchedule.STATUS_REJECTED.equals(s.getStatus())).count();
                changeReq = (int) list.stream().filter(s -> TourSchedule.STATUS_CHANGE_REQUESTED.equals(s.getStatus())).count();
                confirmed = (int) list.stream().filter(s -> TourSchedule.STATUS_CONFIRMED.equals(s.getStatus())).count();
                
                // Add cancellation count to rejected label or handle separately? 
                // I'll update the label logic in succeeded.
                return null;
            }

            @Override protected void succeeded() {
                Platform.runLater(() -> {
                    int cancelReq = (int) list.stream().filter(s -> TourSchedule.STATUS_CANCEL_REQUESTED.equals(s.getStatus())).count();
                    lblStatRejected .setText(String.valueOf(rejected + cancelReq));
                    lblStatChangeReq.setText(String.valueOf(changeReq));
                    lblStatConfirmed.setText(String.valueOf(confirmed));
                    lblStatTotal    .setText(String.valueOf(list.size()));
                    data.setAll(list);
                });
            }

            @Override protected void failed() {
                Platform.runLater(() ->
                        System.err.println("Failed to load schedules: " + getException().getMessage()));
            }
        };
        Thread t = new Thread(task); t.setDaemon(true); t.start();
    }

    // ── CREATE / EDIT dialog ───────────────────────────────────────────────
    @FXML private void handleCreate() { showScheduleDialog(null); }

    @FXML
    private void handleEdit() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        showScheduleDialog(sel);
    }

    /**
     * Shared create/edit dialog.
     * Pass null for create mode, existing TourSchedule for edit mode.
     */
    private void showScheduleDialog(TourSchedule existing) {
        boolean isEdit = existing != null;

        try {
            List<Tour>  tours  = tourSvc.findAll();
            List<Guide> guides = tourSvc.findAllGuides();

            Dialog<ButtonType> dlg = new Dialog<>();
            dlg.setTitle(isEdit ? "Edit Schedule" : "New Schedule");
            dlg.setHeaderText(isEdit ? "✏️ Edit Schedule" : "＋ Create New Schedule");
            dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dlg.getDialogPane().setPrefWidth(520);

            GridPane grid = new GridPane();
            grid.setHgap(12); grid.setVgap(10);
            grid.setPadding(new Insets(16));

            // Fields
            ComboBox<Tour>   cbTour       = new ComboBox<>(FXCollections.observableArrayList(tours));
            ComboBox<Guide>  cbGuide      = new ComboBox<>(FXCollections.observableArrayList(guides));
            DatePicker       datePicker   = new DatePicker(isEdit ? existing.getScheduleDate() : LocalDate.now().plusDays(1));
            TextField        tfStart      = new TextField(isEdit && existing.getStartTime() != null ? existing.getStartTime().format(TIME_FMT) : "09:00");
            TextField        tfEnd        = new TextField(isEdit && existing.getEndTime()   != null ? existing.getEndTime().format(TIME_FMT)   : "11:00");
            Spinner<Integer> spPax        = new Spinner<>(1, 100, isEdit ? existing.getMaxParticipants() : 10);
            TextField        tfMeetPoint  = new TextField(isEdit && existing.getMeetingPoint() != null ? existing.getMeetingPoint() : "");
            TextField        tfAdminNotes = new TextField(isEdit && existing.getAdminNotes()   != null ? existing.getAdminNotes()   : "");

            tfStart.setPromptText("HH:mm");
            tfEnd.setPromptText("HH:mm");
            tfMeetPoint.setPromptText("e.g. Hotel lobby, Gate 3…");
            tfAdminNotes.setPromptText("Optional instructions for the guide…");
            spPax.setEditable(true);

            // Pre-fill combos for edit mode
            if (isEdit) {
                tours .stream().filter(t -> t.getId() == existing.getTourId())  .findFirst().ifPresent(cbTour::setValue);
                guides.stream().filter(g -> g.getId() == existing.getGuideId()) .findFirst().ifPresent(cbGuide::setValue);
            }

            // String converters for display
            cbTour.setConverter(new javafx.util.StringConverter<Tour>() {
                public String toString(Tour t)     { return t == null ? "" : t.getTitle(); }
                public Tour   fromString(String s) { return null; }
            });
            cbGuide.setConverter(new javafx.util.StringConverter<Guide>() {
                public String toString(Guide g)    { return g == null ? "" : g.getFullName(); }
                public Guide  fromString(String s) { return null; }
            });

            // Dynamic Guide Availability Filtering
            tn.esprit.services.GuideAvailabilityService availabilityService = new tn.esprit.services.GuideAvailabilityService();
            Runnable updateAvailableGuides = () -> {
                try {
                    LocalDate d = datePicker.getValue();
                    LocalTime s = LocalTime.parse(tfStart.getText().trim(), TIME_FMT);
                    LocalTime e = LocalTime.parse(tfEnd.getText().trim(), TIME_FMT);
                    
                    List<tn.esprit.entities.GuideAvailability> availabilities = availabilityService.getAvailableSlots(d, s, e);
                    
                    // Extract guides from availabilities
                    java.util.Set<Integer> availableGuideIds = new java.util.HashSet<>();
                    for (tn.esprit.entities.GuideAvailability a : availabilities) {
                        availableGuideIds.add(a.getGuideId());
                    }
                    
                    List<Guide> filteredGuides = new java.util.ArrayList<>();
                    for (Guide g : guides) {
                        if (availableGuideIds.contains(g.getId())) {
                            filteredGuides.add(g);
                        }
                    }
                    cbGuide.setItems(FXCollections.observableArrayList(filteredGuides));
                    if (cbGuide.getValue() != null && !availableGuideIds.contains(cbGuide.getValue().getId())) {
                        cbGuide.setValue(null);
                    }
                } catch (Exception ex) {
                    // Invalid time/date format, keep all guides or disable
                    cbGuide.setItems(FXCollections.observableArrayList(guides));
                }
            };

            datePicker.valueProperty().addListener((o, ov, nv) -> updateAvailableGuides.run());
            tfStart.textProperty().addListener((o, ov, nv) -> updateAvailableGuides.run());
            tfEnd.textProperty().addListener((o, ov, nv) -> updateAvailableGuides.run());
            
            // Initial call
            updateAvailableGuides.run();

            cbTour.setPrefWidth(300); cbGuide.setPrefWidth(300);
            tfMeetPoint.setPrefWidth(300); tfAdminNotes.setPrefWidth(300);

            // Layout
            grid.addRow(0, label("Tour *"),              cbTour);
            grid.addRow(1, label("Guide *"),             cbGuide);
            grid.addRow(2, label("Date *"),              datePicker);
            grid.addRow(3, label("Start (HH:mm) *"),     tfStart);
            grid.addRow(4, label("End   (HH:mm) *"),     tfEnd);
            grid.addRow(5, label("Max Participants:"),   spPax);
            grid.addRow(6, label("Meeting Point:"),      tfMeetPoint);
            grid.addRow(7, label("Notes for Guide:"),    tfAdminNotes);

            // Make second column grow
            ColumnConstraints cc1 = new ColumnConstraints(); cc1.setMinWidth(140);
            ColumnConstraints cc2 = new ColumnConstraints(); cc2.setHgrow(javafx.scene.layout.Priority.ALWAYS);
            grid.getColumnConstraints().addAll(cc1, cc2);

            dlg.getDialogPane().setContent(grid);
            Optional<ButtonType> result = dlg.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) return;

            // Validate
            if (cbTour.getValue() == null || cbGuide.getValue() == null) {
                warn("Tour and Guide are required."); return;
            }
            LocalDate date;
            LocalTime start, end;
            try {
                date  = datePicker.getValue();
                start = LocalTime.parse(tfStart.getText().trim(), TIME_FMT);
                end   = LocalTime.parse(tfEnd.getText().trim(),   TIME_FMT);
            } catch (Exception ex) {
                warn("Invalid time format. Use HH:mm (e.g. 09:00)."); return;
            }
            if (!end.isAfter(start)) { warn("End time must be after start time."); return; }

            if (isEdit) {
                // Update existing
                existing.setTourId       (cbTour.getValue().getId());
                existing.setTour         (cbTour.getValue());
                existing.setGuideId      (cbGuide.getValue().getId());
                existing.setGuide        (cbGuide.getValue());
                existing.setScheduleDate (date);
                existing.setStartTime    (start);
                existing.setEndTime      (end);
                existing.setMaxParticipants(spPax.getValue());
                existing.setMeetingPoint (tfMeetPoint.getText().trim().isEmpty() ? null : tfMeetPoint.getText().trim());
                existing.setAdminNotes   (tfAdminNotes.getText().trim().isEmpty() ? null : tfAdminNotes.getText().trim());
                schedSvc.update(existing);
                info("Schedule updated. ✅");
            } else {
                // Create new
                TourSchedule s = new TourSchedule(
                        cbTour.getValue().getId(), cbGuide.getValue().getId(),
                        date, start, end, spPax.getValue());
                s.setTour        (cbTour.getValue());    // for email
                s.setGuide       (cbGuide.getValue());   // for email
                s.setMeetingPoint(tfMeetPoint.getText().trim().isEmpty() ? null : tfMeetPoint.getText().trim());
                s.setAdminNotes  (tfAdminNotes.getText().trim().isEmpty() ? null : tfAdminNotes.getText().trim());
                schedSvc.create(s);   // saves + emails guide
                info("Schedule created! Guide has been notified by email. 📅");
            }
            handleRefresh();

        } catch (Exception e) { error("Error: " + e.getMessage()); }
    }

    // ── REASSIGN ───────────────────────────────────────────────────────────
    @FXML
    private void handleReassign() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!TourSchedule.STATUS_REJECTED.equals(sel.getStatus())) {
            warn("Only REJECTED schedules can be reassigned."); return;
        }

        try {
            List<Guide> guides = tourSvc.findAllGuides();
            ComboBox<Guide> cbGuide = new ComboBox<>(FXCollections.observableArrayList(guides));
            cbGuide.setConverter(new javafx.util.StringConverter<Guide>() {
                public String toString(Guide g) { return g == null ? "" : g.getFullName(); }
                public Guide fromString(String s) { return null; }
            });
            cbGuide.setPrefWidth(260);

            Dialog<ButtonType> dlg = new Dialog<>();
            dlg.setTitle("Reassign Schedule");
            dlg.setHeaderText("👤 Reassign: " + sel.getSummary());
            dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            VBox vb = new VBox(8, new Label("Select new guide:"), cbGuide);
            vb.setPadding(new Insets(16));
            dlg.getDialogPane().setContent(vb);

            dlg.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
                if (cbGuide.getValue() == null) { warn("Please select a guide."); return; }
                try {
                    schedSvc.reassign(sel.getId(), cbGuide.getValue().getId());
                    handleRefresh();
                    info("Schedule reassigned to " + cbGuide.getValue().getFullName() + ". Status reset to PENDING.");
                } catch (SQLException e) { error(e.getMessage()); }
            });
        } catch (SQLException e) { error(e.getMessage()); }
    }

    // ── ACCEPT / REJECT PROPOSAL ───────────────────────────────────────────
    @FXML
    private void handleAcceptProposal() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!TourSchedule.STATUS_CHANGE_REQUESTED.equals(sel.getStatus())) {
            warn("Only CHANGE_REQUESTED schedules have a proposal to accept."); return;
        }

        String proposedInfo = sel.getProposedDate() != null
                ? sel.getProposedDate().format(DATE_FMT) + " " +
                (sel.getProposedStartTime() != null ? sel.getProposedStartTime().format(TIME_FMT) : "") +
                " → " +
                (sel.getProposedEndTime()   != null ? sel.getProposedEndTime().format(TIME_FMT)   : "")
                : "no date";

        TextInputDialog noteDlg = new TextInputDialog();
        noteDlg.setTitle("Accept Proposal");
        noteDlg.setHeaderText("✅ Accept guide's proposed change?\n\nProposed: " + proposedInfo);
        noteDlg.setContentText("Optional note to guide:");
        noteDlg.showAndWait().ifPresent(note -> {
            try {
                schedSvc.acceptProposal(sel.getId(), note);
                handleRefresh();
                info("Proposal accepted! Schedule updated to guide's proposed time. ✅");
            } catch (SQLException e) { error(e.getMessage()); }
        });
    }

    @FXML
    private void handleRejectProposal() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!TourSchedule.STATUS_CHANGE_REQUESTED.equals(sel.getStatus())) {
            warn("Only CHANGE_REQUESTED schedules have a proposal to reject."); return;
        }

        TextInputDialog noteDlg = new TextInputDialog();
        noteDlg.setTitle("Reject Proposal");
        noteDlg.setHeaderText("❌ Reject the guide's proposed change?\nOriginal schedule will be kept.");
        noteDlg.setContentText("Reason for guide:");
        noteDlg.showAndWait().ifPresent(note -> {
            try {
                schedSvc.rejectProposal(sel.getId(), note);
                handleRefresh();
                info("Proposal rejected. Original schedule kept. Guide has been notified.");
            } catch (SQLException e) { error(e.getMessage()); }
        });
    }

    // ── DELETE ─────────────────────────────────────────────────────────────
    @FXML
    private void handleDelete() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete schedule for:\n" + sel.getSummary() + "\n\nThis cannot be undone.",
                ButtonType.YES, ButtonType.CANCEL);
        confirm.setTitle("Delete Schedule");
        confirm.setHeaderText("⚠️ Confirm deletion");
        confirm.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
            try { schedSvc.delete(sel.getId()); handleRefresh(); info("Schedule deleted."); }
            catch (SQLException e) { error(e.getMessage()); }
        });
    }

    @FXML private void handleRefresh() { loadAsync(); }

    // ── CANCEL MANAGEMENT ──────────────────────────────────────────────────
    @FXML
    private void handleApproveCancel() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!TourSchedule.STATUS_CANCEL_REQUESTED.equals(sel.getStatus())) {
            warn("Only CANCEL_REQUESTED schedules can be approved for cancellation."); return;
        }

        TextInputDialog noteDlg = new TextInputDialog();
        noteDlg.setTitle("Approve Cancellation");
        noteDlg.setHeaderText("✅ Approve the guide's cancellation request?");
        noteDlg.setContentText("Note to guide:");
        noteDlg.showAndWait().ifPresent(note -> {
            try {
                schedSvc.approveCancel(sel.getId(), note);
                handleRefresh();
                info("Cancellation approved. Schedule is now REJECTED and ready for reassignment.");
            } catch (SQLException e) { error(e.getMessage()); }
        });
    }

    @FXML
    private void handleRejectCancel() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!TourSchedule.STATUS_CANCEL_REQUESTED.equals(sel.getStatus())) {
            warn("Only CANCEL_REQUESTED schedules can be rejected."); return;
        }

        TextInputDialog noteDlg = new TextInputDialog();
        noteDlg.setTitle("Reject Cancellation");
        noteDlg.setHeaderText("❌ Reject the guide's cancellation request?\nSchedule will remain CONFIRMED.");
        noteDlg.setContentText("Reason for rejection:");
        noteDlg.showAndWait().ifPresent(note -> {
            try {
                schedSvc.rejectCancel(sel.getId(), note);
                handleRefresh();
                info("Cancellation rejected. Schedule remains CONFIRMED.");
            } catch (SQLException e) { error(e.getMessage()); }
        });
    }

    // ── Helpers ────────────────────────────────────────────────────────────
    private TourSchedule selected() { return tableSchedules.getSelectionModel().getSelectedItem(); }

    private Label label(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:12;-fx-text-fill:#344054;-fx-font-weight:bold;");
        return l;
    }

    private void warn(String msg)  { new Alert(Alert.AlertType.WARNING,     msg, ButtonType.OK).showAndWait(); }
    private void info(String msg)  { new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK).showAndWait(); }
    private void error(String msg) { new Alert(Alert.AlertType.ERROR,       msg, ButtonType.OK).showAndWait(); }
}
