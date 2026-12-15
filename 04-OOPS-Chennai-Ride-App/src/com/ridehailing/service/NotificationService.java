package com.ridehailing.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NotificationService {

    private final List<String> notifications = new ArrayList<>();

    public void notifyCustomer(String customerId, String message) {
        requireRecipient(customerId);
        requireMessage(message);
        addNotification("CUSTOMER " + customerId + ": " + message);
    }

    public void notifyCaptain(String captainId, String message) {
        requireRecipient(captainId);
        requireMessage(message);
        addNotification("CAPTAIN " + captainId + ": " + message);
    }

    public void broadcast(String message) {
        requireMessage(message);
        addNotification("SYSTEM: " + message);
    }

    private void addNotification(String notification) {
        if (notification == null || notification.isBlank()) {
            throw new IllegalArgumentException("Notification cannot be empty");
        }
        notifications.add(notification);
    }

    private static void requireRecipient(String recipientId) {
        if (recipientId == null || recipientId.isBlank()) {
            throw new IllegalArgumentException("Notification recipient is required");
        }
    }

    private static void requireMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Notification cannot be empty");
        }
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public void clearNotifications() {
        notifications.clear();
    }
}