package com.busbooking.service;

import java.time.Duration;
import java.time.LocalDateTime;

/** Cancellation charges by time left before departure. Edit here to match your business rules. */
public final class RefundPolicy {
    private RefundPolicy() {}

    /** Returns the refundable percentage, or -1 when cancellation is closed. */
    public static int percent(LocalDateTime now, LocalDateTime departure) {
        long minutes = Duration.between(now, departure).toMinutes();
        if (minutes >= 48 * 60) return 90;
        if (minutes >= 24 * 60) return 75;
        if (minutes >= 12 * 60) return 50;
        if (minutes >= 2 * 60) return 25;
        return -1;
    }
}
