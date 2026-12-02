package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Passenger {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Booking booking;
    private Long tripSeatId;
    private String seatNumber;
    private String name;
    private int age;
    @Enumerated(EnumType.STRING) @Column(length = 10) private Enums.Gender gender;
    @Column(precision = 10, scale = 2) private BigDecimal fare;
    private LocalDateTime boardedAt;

    public Passenger() {}
    public Passenger(Booking booking, Long tripSeatId, String seatNumber, String name, int age,
                     Enums.Gender gender, BigDecimal fare) {
        this.booking = booking; this.tripSeatId = tripSeatId; this.seatNumber = seatNumber;
        this.name = name; this.age = age; this.gender = gender; this.fare = fare;
    }

    public Long getId() { return id; }
    public Long getTripSeatId() { return tripSeatId; }
    public String getSeatNumber() { return seatNumber; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public Enums.Gender getGender() { return gender; }
    public BigDecimal getFare() { return fare; }
    public LocalDateTime getBoardedAt() { return boardedAt; }
    public void setBoardedAt(LocalDateTime boardedAt) { this.boardedAt = boardedAt; }
}
