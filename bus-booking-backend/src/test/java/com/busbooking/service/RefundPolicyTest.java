package com.busbooking.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RefundPolicyTest {
    private final LocalDateTime departure = LocalDateTime.of(2030, 1, 10, 20, 0);

    @Test
    void percentageDependsOnTimeLeft() {
        assertEquals(90, RefundPolicy.percent(departure.minusHours(48), departure));
        assertEquals(75, RefundPolicy.percent(departure.minusHours(47), departure));
        assertEquals(50, RefundPolicy.percent(departure.minusHours(12), departure));
        assertEquals(25, RefundPolicy.percent(departure.minusHours(2), departure));
        assertEquals(-1, RefundPolicy.percent(departure.minusMinutes(119), departure));
    }
}
