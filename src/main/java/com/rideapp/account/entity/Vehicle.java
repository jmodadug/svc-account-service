package com.rideapp.account.entity;

import com.rideapp.account.enums.VehicleType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "driver_id", nullable = false)
    private UUID driverId;

    @Column(nullable = false, length = 40)
    private String make;

    @Column(nullable = false, length = 40)
    private String model;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false, length = 20)
    private String color;

    @Column(nullable = false, unique = true, length = 12)
    private String plate;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 10)
    private VehicleType vehicleType;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Vehicle() {
    }

    public Vehicle(UUID driverId, String make, String model, int year, String color, String plate,
                   VehicleType vehicleType) {
        this.driverId = driverId;
        this.make = make;
        this.model = model;
        this.year = year;
        this.color = color;
        this.plate = plate;
        this.vehicleType = vehicleType;
    }

    public UUID getId() { return id; }
    public UUID getDriverId() { return driverId; }
    public String getMake() { return make; }
    public String getModel() { return model; }
    public int getYear() { return year; }
    public String getColor() { return color; }
    public String getPlate() { return plate; }
    public VehicleType getVehicleType() { return vehicleType; }
    public boolean isActive() { return active; }
}
