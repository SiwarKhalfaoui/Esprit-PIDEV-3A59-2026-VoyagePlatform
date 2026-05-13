package tn.esprit.utils;

import tn.esprit.entities.AdminNotification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NotificationService {

    private static final List<AdminNotification> notifications = new ArrayList<>();

    private NotificationService() {
    }

    public static synchronized void addUserRegistrationNotification(String nom, String prenom) {
        notifications.add(new AdminNotification(nom, prenom, LocalDateTime.now()));
    }

    public static synchronized List<AdminNotification> getNotifications() {
        return Collections.unmodifiableList(new ArrayList<>(notifications));
    }

    public static synchronized void clearNotifications() {
        notifications.clear();
    }
}
