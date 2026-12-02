package com.busbooking.domain;

import jakarta.persistence.*;

@Entity
public class Bus {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String registrationNo;
    @Column(nullable = false) private String name;
    private boolean airConditioned;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Enums.LayoutType layoutType;
    private int seatRows;
    private boolean active = true;

    public Long getId() { return id; }
    public String getRegistrationNo() { return registrationNo; }
    public String getName() { return name; }
    public boolean isAirConditioned() { return airConditioned; }
    public Enums.LayoutType getLayoutType() { return layoutType; }
    public int getSeatRows() { return seatRows; }
    public boolean isActive() { return active; }

    public void update(String registrationNo, String name, boolean airConditioned, boolean active) {
        this.registrationNo = registrationNo; this.name = name;
        this.airConditioned = airConditioned; this.active = active;
    }
    public void setLayout(Enums.LayoutType layoutType, int seatRows) {
        this.layoutType = layoutType; this.seatRows = seatRows;
    }
}
