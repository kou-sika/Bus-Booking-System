package com.busbooking.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "bus_route")
public class Route {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String source;
    @Column(nullable = false) private String destination;
    private int distanceKm;
    private int durationMinutes;
    private boolean active = true;

    public Long getId() { return id; }
    public String getSource() { return source; }
    public String getDestination() { return destination; }
    public int getDistanceKm() { return distanceKm; }
    public int getDurationMinutes() { return durationMinutes; }
    public boolean isActive() { return active; }

    public void update(String source, String destination, int distanceKm, int durationMinutes, boolean active) {
        this.source = source; this.destination = destination;
        this.distanceKm = distanceKm; this.durationMinutes = durationMinutes; this.active = active;
    }
}
