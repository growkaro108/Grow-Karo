package com.growkaro.backend.DTO;

import java.time.LocalDateTime;

import com.growkaro.backend.entity.Notification;

public record VerificationTaskNotificationView(
        String id,
        String title,
        String message,
        String actionUrl,
        boolean read,
        LocalDateTime createdAt) {

    public static VerificationTaskNotificationView from(Notification notification) {
        return new VerificationTaskNotificationView(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getActionUrl(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
