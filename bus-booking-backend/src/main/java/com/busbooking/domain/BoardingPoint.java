package com.busbooking.domain;

import jakarta.persistence.*;

@Entity
public class BoardingPoint {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Route route;
    @Column(nullable = false) private String name;
    private String address;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Enums.PointType type;
    /** Minutes after the trip's departure time at which the bus reaches this point. */
    private int offsetMinutes;
    private boolean active = true;

    public Long getId() { return id; }
    public Route getRoute() { return route; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public Enums.PointType getType() { return type; }
    public int getOffsetMinutes() { return offsetMinutes; }
    public boolean isActive() { return active; }

    public void update(Route route, String name, String address, Enums.PointType type, int offsetMinutes, boolean active) {
        this.route = route; this.name = name; this.address = address;
        this.type = type; this.offsetMinutes = offsetMinutes; this.active = active;
    }
}
