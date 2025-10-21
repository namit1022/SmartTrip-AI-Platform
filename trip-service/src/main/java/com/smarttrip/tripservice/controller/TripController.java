package com.smarttrip.tripservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.smarttrip.tripservice.model.Trip;
import com.smarttrip.tripservice.model.TripEvent;
import com.smarttrip.tripservice.repository.TripRepository;
import com.smarttrip.tripservice.service.ItineraryMonitorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripRepository tripRepository;

    private final WebClient aiPlannerClient;

    private final RabbitTemplate rabbitTemplate;

    @Autowired
    public TripController(TripRepository tripRepository,
                          RabbitTemplate rabbitTemplate,
                          WebClient.Builder webClientBuilder) {
        this.tripRepository = tripRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.aiPlannerClient = webClientBuilder.baseUrl("http://localhost:8000").build();
    }

    @PostMapping
    public ResponseEntity<Trip> createTrip(@RequestBody Trip trip) {
        try {
            // 1. Call the AI Planner Service to get the itinerary data
            JsonNode itineraryData = aiPlannerClient.post()
                    .uri("/api/ai/generate-itinerary")
                    .bodyValue(trip.toAIRequestJson()) // Assumes a helper method for JSON creation
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block(); // Block for simplicity in a synchronous controller

            // 2. Save the generated itinerary data back to the Trip object
            trip.setItinerariesJson(itineraryData.toString()); // You may need to add setItinerariesJson to Trip.java

            // 3. Save the trip object to the database
            Trip savedTrip = tripRepository.save(trip);

            // 4. Trigger the Alert Service via RabbitMQ (New Step!)
            TripEvent event = new TripEvent(
                    savedTrip.getId(),
                    savedTrip.getDestination(),
                    savedTrip.getStartDate(),
                    "PLAN_GENERATED" // New event type
            );
            rabbitTemplate.convertAndSend(ItineraryMonitorService.EXCHANGE_NAME, ItineraryMonitorService.ROUTING_KEY, event);

            return new ResponseEntity<>(savedTrip, HttpStatus.CREATED);
        } catch (Exception e) {
            e.printStackTrace();
            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Trip>> getTripsByUserId(@PathVariable Long userId) {
        List<Trip> trips = tripRepository.findByUserId(userId);
        return new ResponseEntity<>(trips, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Trip> getTripById(@PathVariable Long id) {
        Optional<Trip> tripData = tripRepository.findById(id);
        return tripData.map(trip -> new ResponseEntity<>(trip, HttpStatus.OK))
                .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    // This is the endpoint that calls the AI service
    @PostMapping("/generate-suggestion")
    public Mono<JsonNode> getItinerarySuggestion(@RequestBody JsonNode requestBody) {
        return this.aiPlannerClient.post()
                .uri("/api/ai/generate-itinerary")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(JsonNode.class);
    }
}