package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** One physical seat in a bus layout. rowNo/colNo drive the seat map drawn by the UI. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"bus_id", "seatNumber"}))
public class Seat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "bus_id") private Bus bus;
    @Column(nullable = false) private String seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private Enums.Deck deck;
    private int rowNo;
    private int colNo;
    private boolean sleeper;
    private boolean ladiesOnly;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal surcharge = BigDecimal.ZERO;
    private boolean active = true;

    public Seat() {}
    public Seat(Bus bus, String seatNumber, Enums.Deck deck, int rowNo, int colNo, boolean sleeper) {
        this.bus = bus; this.seatNumber = seatNumber; this.deck = deck;
        this.rowNo = rowNo; this.colNo = colNo; this.sleeper = sleeper;
    }

    public Long getId() { return id; }
    public Bus getBus() { return bus; }
    public String getSeatNumber() { return seatNumber; }
    public Enums.Deck getDeck() { return deck; }
    public int getRowNo() { return rowNo; }
    public int getColNo() { return colNo; }
    public boolean isSleeper() { return sleeper; }
    public boolean isLadiesOnly() { return ladiesOnly; }
    public BigDecimal getSurcharge() { return surcharge; }
    public boolean isActive() { return active; }

    public void configure(boolean ladiesOnly, BigDecimal surcharge, boolean active) {
        this.ladiesOnly = ladiesOnly; this.surcharge = surcharge; this.active = active;
    }
}
