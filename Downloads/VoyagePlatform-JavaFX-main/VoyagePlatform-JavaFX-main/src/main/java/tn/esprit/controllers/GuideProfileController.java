package tn.esprit.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import org.mindrot.jbcrypt.BCrypt;
import tn.esprit.entities.Guide;
import tn.esprit.services.GuideService;
import tn.esprit.utils.GuideSessionManager;
import tn.esprit.utils.UIUtils;

import java.io.File;
import java.sql.SQLException;

public class GuideProfileController {

    @FXML private TextField     tfFullName;
    @FXML private TextField     tfEmail;
    @FXML private TextField     tfPhone;
    @FXML private ImageView     imgAvatar;
    @FXML private Label         lblImageName;

    // Password change section
    @FXML private PasswordField pfCurrentPassword;
    @FXML private PasswordField pfNewPassword;
    @FXML private PasswordField pfConfirmPassword;

    @FXML private Label lblProfileError;
    @FXML private Label lblPasswordError;
    @FXML private Label lblProfileSuccess;
    @FXML private Label lblPasswordSuccess;

    private final GuideService service = new GuideService();
    private String newImagePath = null;

    // ── Symfony uploads base path ──────────────────────────────────────────
    private static final String SYMFONY_GUIDES_PATH =
            "C:\\Users\\YatoSama\\Desktop\\projet Pi\\TestClone\\public\\uploads\\guides\\";

    @FXML
    public void initialize() {
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        tfFullName.setText(guide.getFullName());
        tfEmail.setText   (guide.getEmail());
        tfPhone.setText   (guide.getPhone() != null ? guide.getPhone() : "");

        if (guide.getImagePath() != null && !guide.getImagePath().trim().isEmpty()) {
            File f = resolveImageFile(guide.getImagePath());
            if (f != null && f.exists()) {
                UIUtils.setCircularImage(imgAvatar, new Image(f.toURI().toString()));
                lblImageName.setText(f.getName());
            }
        }
    }

    /**
     * Resolves an image path stored in the DB.
     * Tries the Symfony uploads folder first, then falls back to treating it as an absolute path.
     */
    private File resolveImageFile(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return null;

        // 1. Try Symfony uploads folder (just the filename stored in DB)
        File f = new File(SYMFONY_GUIDES_PATH + imagePath);
        if (f.exists()) return f;

        // 2. Fallback: treat as absolute path (legacy behaviour)
        f = new File(imagePath);
        if (f.exists()) return f;

        return null;
    }

    @FXML
    private void handleChoosePhoto() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Photo");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File f = chooser.showOpenDialog(tfFullName.getScene().getWindow());
        if (f != null) {
            try {
                // Copy chosen file into Symfony uploads/guides/ so both JavaFX and Symfony see it
                File dest = new File(SYMFONY_GUIDES_PATH + f.getName());
                java.nio.file.Files.copy(
                        f.toPath(), dest.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                // Save only the filename — resolveImageFile() will prepend the path
                newImagePath = f.getName();
                UIUtils.setCircularImage(imgAvatar, new Image(dest.toURI().toString()));
                lblImageName.setText(f.getName());
            } catch (Exception e) {
                showProfileError("Could not copy image: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleSaveProfile() {
        clearMessages();
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        String name  = tfFullName.getText().trim();
        String email = tfEmail.getText().trim();
        String phone = tfPhone.getText().trim();

        if (name.isEmpty())       { showProfileError("Full name is required.");  return; }
        if (!email.contains("@")) { showProfileError("Enter a valid email.");     return; }

        guide.setFullName(name);
        guide.setEmail   (email);
        guide.setPhone   (phone);
        if (newImagePath != null) guide.setImagePath(newImagePath);

        // Don't send a new password — update() checks for null/blank
        guide.setPassword(null);

        try {
            service.update(guide);
            GuideSessionManager.setCurrentGuide(guide);
            showProfileSuccess("✅ Profile updated successfully!");
        } catch (IllegalArgumentException e) {
            showProfileError("⚠ " + e.getMessage());
        } catch (SQLException e) {
            showProfileError("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void handleChangePassword() {
        clearMessages();
        Guide guide = GuideSessionManager.getCurrentGuide();
        if (guide == null) return;

        String current = pfCurrentPassword.getText();
        String newPwd  = pfNewPassword.getText();
        String confirm = pfConfirmPassword.getText();

        if (current.isEmpty())       { showPasswordError("Enter your current password.");    return; }
        if (newPwd.length() < 8)     { showPasswordError("New password must be 8+ chars."); return; }
        if (!newPwd.equals(confirm)) { showPasswordError("Passwords do not match.");         return; }

        if (guide.getPassword() == null || !BCrypt.checkpw(current, guide.getPassword())) {
            showPasswordError("Current password is incorrect.");
            return;
        }

        String hashed = BCrypt.hashpw(newPwd, BCrypt.gensalt(12));
        guide.setPassword(hashed);

        try {
            service.update(guide);
            GuideSessionManager.setCurrentGuide(guide);
            pfCurrentPassword.clear();
            pfNewPassword.clear();
            pfConfirmPassword.clear();
            showPasswordSuccess("✅ Password changed successfully!");
        } catch (Exception e) {
            showPasswordError("Error: " + e.getMessage());
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private void clearMessages() {
        setLabel(lblProfileError,    "", false);
        setLabel(lblProfileSuccess,  "", false);
        setLabel(lblPasswordError,   "", false);
        setLabel(lblPasswordSuccess, "", false);
    }
    private void showProfileError  (String m) { setLabel(lblProfileError,   m, true); }
    private void showProfileSuccess(String m) { setLabel(lblProfileSuccess, m, true); }
    private void showPasswordError (String m) { setLabel(lblPasswordError,  m, true); }
    private void showPasswordSuccess(String m){ setLabel(lblPasswordSuccess, m, true); }

    private void setLabel(Label lbl, String text, boolean visible) {
        if (lbl == null) return;
        lbl.setText(text);
        lbl.setVisible(visible);
        lbl.setManaged(visible);
    }
}