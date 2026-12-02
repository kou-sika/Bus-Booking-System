package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 12) private String pnr;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private User user;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Trip trip;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private BoardingPoint boardingPoint;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private BoardingPoint droppingPoint;
    @Column(nullable = false) private String contactPhone;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Enums.BookingStatus status = Enums.BookingStatus.PENDING_PAYMENT;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Enums.WhatsAppStatus whatsappStatus = Enums.WhatsAppStatus.NOT_SENT;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Passenger> passengers = new ArrayList<>();

    public Booking() {}
    public Booking(String pnr, User user, Trip trip, BoardingPoint boarding, BoardingPoint dropping,
                   String contactPhone, BigDecimal totalAmount, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.pnr = pnr; this.user = user; this.trip = trip; this.boardingPoint = boarding;
        this.droppingPoint = dropping; this.contactPhone = contactPhone; this.totalAmount = totalAmount;
        this.createdAt = createdAt; this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public String getPnr() { return pnr; }
    public User getUser() { return user; }
    public Trip getTrip() { return trip; }
    public BoardingPoint getBoardingPoint() { return boardingPoint; }
    public BoardingPoint getDroppingPoint() { return droppingPoint; }
    public String getContactPhone() { return contactPhone; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Enums.BookingStatus getStatus() { return status; }
    public Enums.WhatsAppStatus getWhatsappStatus() { return whatsappStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public List<Passenger> getPassengers() { return passengers; }
    public void setStatus(Enums.BookingStatus status) { this.status = status; }
}
