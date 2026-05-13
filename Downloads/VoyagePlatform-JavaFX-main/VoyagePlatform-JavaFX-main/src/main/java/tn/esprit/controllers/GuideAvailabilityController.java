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
import tn.esprit.entities.TourSchedule;
import tn.esprit.services.ScheduleService;
import tn.esprit.utils.GuideSessionManager;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class GuideAvailabilityController {

    // ── Stat cards ─────────────────────────────────────────────────────────
    // fx:id MUST match GuideAvailability.fxml
    @FXML private Label lblPending;
    @FXML private Label lblConfirmed;
    @FXML private Label lblRejected;
    @FXML private Label lblChangeReq;

    // ── Table ──────────────────────────────────────────────────────────────
    @FXML private TableView<TourSchedule>           tableSchedules;
    @FXML private TableColumn<TourSchedule, String> colTour;
    @FXML private TableColumn<TourSchedule, String> colDate;
    @FXML private TableColumn<TourSchedule, String> colStart;
    @FXML private TableColumn<TourSchedule, String> colEnd;
    @FXML private TableColumn<TourSchedule, String> colMeeting;    // ← meetingPoint
    @FXML private TableColumn<TourSchedule, String> colStatus;
    @FXML private TableColumn<TourSchedule, String> colAdminNote;

    // ── Slots Table ────────────────────────────────────────────────────────
    @FXML private TableView<tn.esprit.entities.GuideAvailability> tableSlots;
    @FXML private TableColumn<tn.esprit.entities.GuideAvailability, String> colSlotDate;
    @FXML private TableColumn<tn.esprit.entities.GuideAvailability, String> colSlotStart;
    @FXML private TableColumn<tn.esprit.entities.GuideAvailability, String> colSlotEnd;
    @FXML private TableColumn<tn.esprit.entities.GuideAvailability, String> colSlotMaxPax;
    @FXML private TableColumn<tn.esprit.entities.GuideAvailability, String> colSlotBooked;

    // ── Filter / Action bar ────────────────────────────────────────────────
    @FXML private ComboBox<String> cbFilter;
    @FXML private HBox             actionBar;

    // ── State ──────────────────────────────────────────────────────────────
    private final ScheduleService              service  = new ScheduleService();
    private final tn.esprit.services.GuideAvailabilityService slotService = new tn.esprit.services.GuideAvailabilityService();
    private final ObservableList<TourSchedule> data     = FXCollections.observableArrayList();
    private final ObservableList<tn.esprit.entities.GuideAvailability> slotData = FXCollections.observableArrayList();
    private       FilteredList<TourSchedule>   filtered;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    // ── Init ───────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        setupFilter();
        loadAsync();
        if (actionBar != null) actionBar.setVisible(false);
        tableSchedules.getSelectionModel().selectedItemProperty()
                .addListener((obs, o, n) -> {
                    if (actionBar != null) actionBar.setVisible(n != null);
                });
    }

    // ── Table setup ────────────────────────────────────────────────────────
    private void setupTable() {
        colTour.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTour() != null ? c.getValue().getTour().getTitle() : "—"));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getScheduleDate() != null
                        ? c.getValue().getScheduleDate().format(DATE_FMT) : "—"));
        colStart.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStartTime() != null
                        ? c.getValue().getStartTime().format(TIME_FMT) : "—"));
        colEnd.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getEndTime() != null
                        ? c.getValue().getEndTime().format(TIME_FMT) : "—"));
        colMeeting.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getMeetingPoint() != null ? c.getValue().getMeetingPoint() : "—"));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatusLabel()));
        colAdminNote.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getAdminNotes() != null ? c.getValue().getAdminNotes() : ""));

        // Color-coded status column
        colStatus.setCellFactory(col -> new TableCell<TourSchedule, String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                if      (item.contains("Confirmed") || item.contains("Accepted"))
                    setStyle("-fx-text-fill:#027A48;-fx-font-weight:bold;");
                else if (item.contains("Pending"))
                    setStyle("-fx-text-fill:#B54708;-fx-font-weight:bold;");
                else if (item.contains("Rejected") || item.contains("Refused"))
                    setStyle("-fx-text-fill:#B42318;-fx-font-weight:bold;");
                else if (item.contains("Change"))
                    setStyle("-fx-text-fill:#175CD3;-fx-font-weight:bold;");
                else if (item.contains("Cancel Requested"))
                    setStyle("-fx-text-fill:#D92D20;-fx-font-weight:bold;");
                else
                    setStyle("-fx-text-fill:#667085;");
            }
        });

        // Row tints
        tableSchedules.setRowFactory(tv -> new TableRow<TourSchedule>() {
            @Override protected void updateItem(TourSchedule item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) { setStyle(""); return; }
                if (item.needsGuideAction())
                    setStyle("-fx-background-color:#FFFAEB;");   // yellow — act now
                else if (item.isConfirmed() || TourSchedule.STATUS_CHANGE_ACCEPTED.equals(item.getStatus()))
                    setStyle("-fx-background-color:#F0FDF4;");   // green — done
                else
                    setStyle("");
            }
        });

        filtered = new FilteredList<>(data, p -> true);
        tableSchedules.setItems(filtered);

        // Slots table setup
        if (tableSlots != null) {
            colSlotDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().format(DATE_FMT)));
            colSlotStart.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStartTime().format(TIME_FMT)));
            colSlotEnd.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEndTime().format(TIME_FMT)));
            colSlotMaxPax.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getMaxPeople())));
            colSlotBooked.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getBookedPeople() + " / " + c.getValue().getMaxPeople()
            ));
            tableSlots.setItems(slotData);
        }
    }

    // ── Filter ─────────────────────────────────────────────────────────────
    private void setupFilter() {
        if (cbFilter == null) return;
        cbFilter.setItems(FXCollections.observableArrayList(
                "All", "⏳ Needs my response", "✅ Confirmed",
                "❌ Rejected", "🔁 Change Requested", "🚫 Cancel Requested"));
        cbFilter.setValue("All");
        cbFilter.valueProperty().addListener((o, ov, nv) -> applyFilter());
    }

    private void applyFilter() {
        if (cbFilter == null) return;
        String f = cbFilter.getValue();
        filtered.setPredicate(s -> {
            String val = (f == null) ? "All" : f;
            switch (val) {
                case "⏳ Needs my response": return s.needsGuideAction();
                case "✅ Confirmed":         return s.isConfirmed() || TourSchedule.STATUS_CHANGE_ACCEPTED.equals(s.getStatus());
                case "❌ Rejected":          return s.isRejected();
                case "🔁 Change Requested":  return s.isChangeRequested();
                case "🚫 Cancel Requested":  return s.isCancelRequested();
                default:                   return true;
            }
        });
    }

    // ── Load ───────────────────────────────────────────────────────────────
    private void loadAsync() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        Task<Void> task = new Task<Void>() {
            List<TourSchedule> list;
            List<tn.esprit.entities.GuideAvailability> slots;
            int pending, confirmed, rejected, changeReq;

            @Override protected Void call() throws Exception {
                list = service.findByGuideId(guide.getId());
                slots = slotService.getAvailabilitiesByGuide(guide.getId());
                pending   = (int) list.stream().filter(TourSchedule::needsGuideAction).count();
                confirmed = (int) list.stream().filter(s ->
                        s.isConfirmed() || TourSchedule.STATUS_CHANGE_ACCEPTED.equals(s.getStatus())).count();
                rejected  = (int) list.stream().filter(TourSchedule::isRejected).count();
                changeReq = (int) list.stream().filter(TourSchedule::isChangeRequested).count();
                return null;
            }

            @Override protected void succeeded() {
                Platform.runLater(() -> {
                    if (lblPending   != null) lblPending  .setText(String.valueOf(pending));
                    if (lblConfirmed != null) lblConfirmed.setText(String.valueOf(confirmed));
                    if (lblRejected  != null) lblRejected .setText(String.valueOf(rejected));
                    if (lblChangeReq != null) lblChangeReq.setText(String.valueOf(changeReq));
                    data.setAll(list);
                    if (tableSlots != null) slotData.setAll(slots);
                });
            }

            @Override protected void failed() {
                Platform.runLater(() ->
                        System.err.println("Failed to load schedules: " + getException().getMessage()));
            }
        };
        Thread t = new Thread(task); t.setDaemon(true); t.start();
    }

    // ── Guide actions ──────────────────────────────────────────────────────

    /** ✅ Accept */
    @FXML
    private void handleAccept() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!sel.needsGuideAction()) {
            warn("You can only accept PENDING or CHANGE_REFUSED schedules."); return;
        }

        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                "Accept this schedule?\n\n" + sel.getSummary(),
                ButtonType.YES, ButtonType.CANCEL);
        a.setTitle("Accept Schedule"); a.setHeaderText("✅ Confirm acceptance");
        a.showAndWait().filter(b -> b == ButtonType.YES).ifPresent(b -> {
            try { service.accept(sel.getId()); loadAsync(); info("✅ Schedule confirmed! Admin notified."); }
            catch (SQLException e) { error(e.getMessage()); }
        });
    }

    /** ❌ Reject / Cancel */
    @FXML
    private void handleReject() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        
        if (sel.isConfirmed()) {
            // Request Cancellation
            TextInputDialog dlg = new TextInputDialog();
            dlg.setTitle("Cancel Schedule");
            dlg.setHeaderText("🚫 Request Cancellation: " + sel.getSummary());
            dlg.setContentText("Reason for cancellation (required):");
            dlg.getEditor().setPromptText("e.g. Unforeseen emergency");

            dlg.showAndWait().ifPresent(reason -> {
                if (reason.trim().isEmpty()) { warn("Please provide a reason."); return; }
                try { 
                    service.requestCancel(sel.getId(), reason.trim()); 
                    loadAsync();
                    info("🚫 Cancellation requested. Admin will review and respond."); 
                }
                catch (SQLException e) { error(e.getMessage()); }
            });
            return;
        }

        if (!sel.isPending()) { warn("You can only reject PENDING schedules or cancel CONFIRMED ones."); return; }

        TextInputDialog dlg = new TextInputDialog();
        dlg.setTitle("Reject Schedule");
        dlg.setHeaderText("❌ Reject: " + sel.getSummary());
        dlg.setContentText("Reason (required):");
        dlg.getEditor().setPromptText("e.g. Already booked on this date");

        dlg.showAndWait().ifPresent(reason -> {
            if (reason.trim().isEmpty()) { warn("Please provide a reason."); return; }
            try { service.reject(sel.getId(), reason.trim()); loadAsync();
                info("❌ Rejected. Admin will be notified to reassign."); }
            catch (SQLException e) { error(e.getMessage()); }
        });
    }

    /** 🔁 Propose Change */
    @FXML
    private void handleProposeChange() {
        TourSchedule sel = selected();
        if (sel == null) { warn("Select a schedule first."); return; }
        if (!sel.needsGuideAction()) {
            warn("You can only propose a change for PENDING or CHANGE_REFUSED schedules."); return;
        }

        Dialog<ButtonType> dlg = new Dialog<>();
        dlg.setTitle("Propose Change");
        dlg.setHeaderText("🔁 Propose new date/time for:\n" + sel.getSummary());
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.getDialogPane().setPrefWidth(480);

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10);
        grid.setPadding(new Insets(16));

        DatePicker datePicker = new DatePicker(
                sel.getScheduleDate() != null ? sel.getScheduleDate() : LocalDate.now().plusDays(1));
        TextField tfStart = new TextField(
                sel.getStartTime() != null ? sel.getStartTime().format(TIME_FMT) : "09:00");
        TextField tfEnd   = new TextField(
                sel.getEndTime()   != null ? sel.getEndTime().format(TIME_FMT)   : "11:00");
        TextArea  taNote  = new TextArea();
        taNote.setPromptText("Explain why you need a different time…");
        taNote.setPrefRowCount(2); taNote.setWrapText(true);
        tfStart.setPromptText("HH:mm"); tfEnd.setPromptText("HH:mm");

        ColumnConstraints c1 = new ColumnConstraints(); c1.setMinWidth(140);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        grid.addRow(0, label("Proposed Date *"), datePicker);
        grid.addRow(1, label("Start Time *"),    tfStart);
        grid.addRow(2, label("End Time *"),      tfEnd);
        grid.addRow(3, label("Your Note *"),     taNote);

        dlg.getDialogPane().setContent(grid);
        Optional<ButtonType> result = dlg.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) return;

        LocalDate proposedDate;
        LocalTime proposedStart, proposedEnd;
        try {
            proposedDate  = datePicker.getValue();
            proposedStart = LocalTime.parse(tfStart.getText().trim(), TIME_FMT);
            proposedEnd   = LocalTime.parse(tfEnd.getText().trim(),   TIME_FMT);
        } catch (Exception ex) {
            warn("Invalid time format. Use HH:mm (e.g. 09:00)."); return;
        }

        if (!proposedEnd.isAfter(proposedStart)) { warn("End time must be after start time."); return; }
        if (taNote.getText().trim().isEmpty())    { warn("Please add a note for your request."); return; }

        try {
            service.proposeChange(sel.getId(), proposedDate, proposedStart, proposedEnd,
                    taNote.getText().trim());
            loadAsync();
            info("🔁 Change request sent! Admin will review and respond.");
        } catch (SQLException e) { error(e.getMessage()); }
    }

    // ── Manage Slots ───────────────────────────────────────────────────────
    
    @FXML
    private void handleAddSlot() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;
        
        Dialog<ButtonType> dlg = new Dialog<>();
        dlg.setTitle("Add Availability Slot");
        dlg.setHeaderText("＋ Add New Availability Slot");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10);
        grid.setPadding(new Insets(16));
        
        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        TextField tfStart = new TextField("09:00");
        TextField tfEnd = new TextField("11:00");
        Spinner<Integer> spPax = new Spinner<>(1, 100, 10);
        spPax.setEditable(true);
        
        tfStart.setPromptText("HH:mm");
        tfEnd.setPromptText("HH:mm");
        
        grid.addRow(0, label("Date *"), datePicker);
        grid.addRow(1, label("Start Time *"), tfStart);
        grid.addRow(2, label("End Time *"), tfEnd);
        grid.addRow(3, label("Max People *"), spPax);
        
        dlg.getDialogPane().setContent(grid);
        Optional<ButtonType> result = dlg.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                LocalDate date = datePicker.getValue();
                LocalTime start = LocalTime.parse(tfStart.getText().trim(), TIME_FMT);
                LocalTime end = LocalTime.parse(tfEnd.getText().trim(), TIME_FMT);
                
                if (!end.isAfter(start)) {
                    warn("End time must be after start time.");
                    return;
                }
                
                tn.esprit.entities.GuideAvailability slot = new tn.esprit.entities.GuideAvailability();
                slot.setGuideId(guide.getId());
                slot.setDate(date);
                slot.setStartTime(start);
                slot.setEndTime(end);
                slot.setMaxPeople(spPax.getValue());
                slot.setAvailable(true);
                
                slotService.add(slot);
                handleRefresh();
                info("Availability slot added successfully.");
            } catch (Exception e) {
                warn("Invalid time format. Use HH:mm (e.g. 09:00).");
            }
        }
    }
    
    @FXML
    private void handleDeleteSlot() {
        if (tableSlots == null) return;
        tn.esprit.entities.GuideAvailability sel = tableSlots.getSelectionModel().getSelectedItem();
        if (sel == null) {
            warn("Select a slot first.");
            return;
        }
        
        if (sel.getBookedPeople() > 0) {
            warn("Cannot delete a slot that already has bookings.");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete this availability slot?", ButtonType.YES, ButtonType.CANCEL);
        confirm.showAndWait().ifPresent(b -> {
            if (b == ButtonType.YES) {
                slotService.delete(sel.getId());
                handleRefresh();
                info("Slot deleted.");
            }
        });
    }

    @FXML private void handleRefresh() { loadAsync(); }

    // ── Helpers ────────────────────────────────────────────────────────────
    private TourSchedule selected() { return tableSchedules.getSelectionModel().getSelectedItem(); }

    private Label label(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size:12;-fx-font-weight:bold;-fx-text-fill:#344054;");
        return l;
    }

    private void warn(String msg)  { new Alert(Alert.AlertType.WARNING,     msg, ButtonType.OK).showAndWait(); }
    private void info(String msg)  { new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK).showAndWait(); }
    private void error(String msg) { new Alert(Alert.AlertType.ERROR,       msg, ButtonType.OK).showAndWait(); }
}
