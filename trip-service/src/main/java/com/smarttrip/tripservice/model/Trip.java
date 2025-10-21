package com.smarttrip.tripservice.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "trips")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(length = 500)
    private String destination;
    private LocalDate startDate;
    private LocalDate endDate;
    private Double budget;
    @Column(columnDefinition = "TEXT")
    private String itinerariesJson;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Itinerary> itineraries = new ArrayList<>();

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Double getBudget() {
        return budget;
    }

    public void setBudget(Double budget) {
        this.budget = budget;
    }

    public List<Itinerary> getItineraries() {
        return itineraries;
    }

    public void setItineraries(List<Itinerary> itineraries) {
        this.itineraries = itineraries;
    }

    public String getItinerariesJson() { return itinerariesJson; }
    public void setItinerariesJson(String itinerariesJson) { this.itinerariesJson = itinerariesJson; }

    // Add this method to the Trip class
    public Map<String, Object> toAIRequestJson() {
        Map<String, Object> request = new HashMap<>();
        request.put("destination", this.destination);

        // Calculate duration from start and end dates
        int durationDays = 3; // default
        if (this.startDate != null && this.endDate != null) {
            durationDays = (int) ChronoUnit.DAYS.between(this.startDate, this.endDate) + 1;
        }
        request.put("duration_days", durationDays);
        request.put("interests", Arrays.asList("food", "history"));

        return request;
    }
}