package com.smarttrip.tripservice.model;

import java.time.LocalDate;
import java.io.Serializable;


public class TripEvent implements Serializable{
    private static final long serialVersionUID = 1L;
    private Long tripId;
    private String destination;
    private LocalDate startDate;
    private String eventType; // e.g., CHECK_TRAFFIC, CHECK_WEATHER

    // Constructor (using Lombok @Data is recommended, but for now, manual is fine)
    public TripEvent(Long tripId, String destination, LocalDate startDate, String eventType) {
        this.tripId = tripId;
        this.destination = destination;
        this.startDate = startDate;
        this.eventType = eventType;
    }

    // Getters (Essential since we skipped Lombok here for simplicity)
    public Long getTripId() { return tripId; }
    public String getDestination() { return destination; }
    public LocalDate getStartDate() { return startDate; }
    public String getEventType() { return eventType; }
}