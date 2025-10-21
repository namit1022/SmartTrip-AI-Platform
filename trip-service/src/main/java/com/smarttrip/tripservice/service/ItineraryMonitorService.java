package com.smarttrip.tripservice.service;

import com.smarttrip.tripservice.model.Trip;
import com.smarttrip.tripservice.model.TripEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.smarttrip.tripservice.repository.TripRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.time.temporal.ChronoUnit;


import com.fasterxml.jackson.databind.ObjectMapper; // <-- NEW IMPORT

@Service
public class ItineraryMonitorService {

    @Autowired
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private TripRepository tripRepository;

    // Autowire ObjectMapper to convert the object to a JSON String
    @Autowired
    private ObjectMapper objectMapper;

    public static final String EXCHANGE_NAME = "smarttrip.events";
    public static final String ROUTING_KEY = "event.itinerary.check";

    @Scheduled(fixedRate = 60000) // Runs every 60 seconds
    public void checkForUpcomingItineraryEvents() {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1); // Define the window: today until tomorrow

        // 1. Query the database for trips starting in the next 24 hours
        List<Trip> upcomingTrips = tripRepository.findByStartDateAfterAndStartDateBefore(
                today.minusDays(1), // Start searching slightly before today to catch trips starting today
                tomorrow
        );

        if (upcomingTrips.isEmpty()) {
            System.out.println("Scheduler running: No trips starting in the next 24 hours. Idle.");
            return;
        }

        System.out.println("Scheduler running: Found " + upcomingTrips.size() + " upcoming trip(s). Sending messages...");

        for (Trip trip : upcomingTrips) {
            // 2. Create the TripEvent object using the REAL data from the DB
            TripEvent event = new TripEvent(
                    trip.getId(),
                    trip.getDestination(),
                    trip.getStartDate(),
                    "CHECK_DEPARTURE_TIME" // The specific alert type we are triggering
            );

            // 3. Send the message
            try {
                String jsonMessage = objectMapper.writeValueAsString(event);
                rabbitTemplate.convertAndSend(EXCHANGE_NAME, ROUTING_KEY, jsonMessage);
                System.out.println("Sent message for Trip ID: " + trip.getId() + " to Destination: " + trip.getDestination());
            } catch (Exception e) {
                System.err.println("Failed to serialize TripEvent for ID " + trip.getId() + ": " + e.getMessage());
            }
        }
    }
}