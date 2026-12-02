package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A scheduled run of a bus on a route with a driver. */
@Entity
public class Trip {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Route route;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Bus bus;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Driver driver;
    @Column(nullable = false) private LocalDateTime departureTime;
    @Column(nullable = false) private LocalDateTime arrivalTime;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal baseFare;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Enums.TripStatus status = Enums.TripStatus.SCHEDULED;

    public Trip() {}
    public Trip(Route route, Bus bus, Driver driver, LocalDateTime departureTime, BigDecimal baseFare) {
        this.route = route; this.bus = bus; this.driver = driver;
        this.departureTime = departureTime;
        this.arrivalTime = departureTime.plusMinutes(route.getDurationMinutes());
        this.baseFare = baseFare;
    }

    public Long getId() { return id; }
    public Route getRoute() { return route; }
    public Bus getBus() { return bus; }
    public Driver getDriver() { return driver; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public BigDecimal getBaseFare() { return baseFare; }
    public Enums.TripStatus getStatus() { return status; }
    public void setStatus(Enums.TripStatus status) { this.status = status; }
    public void setDriver(Driver driver) { this.driver = driver; }
}
