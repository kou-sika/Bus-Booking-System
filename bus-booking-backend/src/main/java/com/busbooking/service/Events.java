package com.busbooking.service;

/** Published inside a transaction and handled only after it commits. */
public final class Events {
    private Events() {}

    public record SeatsChanged(Long tripId) {}
    public record BookingConfirmed(Long bookingId) {}
}
