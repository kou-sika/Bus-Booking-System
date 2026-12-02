package com.busbooking.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Driver {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String name;
    @Column(nullable = false) private String phone;
    @Column(nullable = false, unique = true) private String licenseNo;
    @Column(nullable = false) private LocalDate licenseExpiry;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Enums.DriverStatus status;

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getLicenseNo() { return licenseNo; }
    public LocalDate getLicenseExpiry() { return licenseExpiry; }
    public Enums.DriverStatus getStatus() { return status; }

    public void update(String name, String phone, String licenseNo, LocalDate licenseExpiry, Enums.DriverStatus status) {
        this.name = name; this.phone = phone; this.licenseNo = licenseNo;
        this.licenseExpiry = licenseExpiry; this.status = status;
    }
}
