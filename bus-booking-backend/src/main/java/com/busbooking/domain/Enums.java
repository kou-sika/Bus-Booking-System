package com.busbooking.domain;

public final class Enums {
    private Enums() {}

    public enum Role { ADMIN, CONDUCTOR, CUSTOMER }
    public enum LayoutType { SEATER_2X2, SEATER_2X3, SLEEPER_2X1 }
    public enum Deck { LOWER, UPPER }
    public enum PointType { BOARDING, DROPPING }
    public enum Gender { MALE, FEMALE, OTHER }
    public enum DriverStatus { ACTIVE, ON_LEAVE, INACTIVE }
    public enum TripStatus { SCHEDULED, CANCELLED, COMPLETED }
    public enum SeatStatus { AVAILABLE, HELD, BOOKED }
    public enum BookingStatus { PENDING_PAYMENT, CONFIRMED, CANCELLED, EXPIRED }
    public enum PaymentStatus { CREATED, SUCCESS, PARTIALLY_REFUNDED, REFUNDED }
    public enum RefundStatus { REQUESTED, PROCESSING, PROCESSED, FAILED, REJECTED }
    public enum WhatsAppStatus { NOT_SENT, SENT, SIMULATED, FAILED }
}
