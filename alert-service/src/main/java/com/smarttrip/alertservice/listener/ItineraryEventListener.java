package com.smarttrip.alertservice.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class ItineraryEventListener {

    public static final String QUEUE_NAME = "q.itinerary.checks";

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${weather.api.key}") // Loads the key from application.properties
    private String weatherApiKey;

    private final WebClient tripServiceClient;
    private final WebClient weatherApiClient; // A separate client for the weather API

    @Autowired
    public ItineraryEventListener(WebClient.Builder webClientBuilder) {
        // Client to talk to our own system via the Gateway
        this.tripServiceClient = webClientBuilder.clone().baseUrl("http://localhost:8080").build();
        // A new client to talk to the external weather API
        this.weatherApiClient = webClientBuilder.clone().baseUrl("https://api.openweathermap.org").build();
    }

    @RabbitListener(queues = QUEUE_NAME, messageConverter = "jsonMessageConverter")
    public void handleItineraryCheckEvent(String messageJson) {
        try {
            JsonNode rootNode = objectMapper.readTree(messageJson);
            Long tripId = rootNode.get("tripId").asLong();
            String eventType = rootNode.get("eventType").asText();

            System.out.println("=================================================");
            System.out.println("Received event: Type=" + eventType + ", Trip ID=" + tripId);
            System.out.println("Fetching full trip details via Gateway...");

            this.tripServiceClient.get()
                    .uri("/api/trips/{id}", tripId)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .subscribe(tripDetails -> {
                        String destination = tripDetails.get("destination").asText();

                        System.out.println("   -> Successfully fetched trip details for Trip ID: " + tripId);
                        System.out.println("   -> Destination: " + destination);

                        fetchAndProcessWeather(destination);

                    }, error -> {
                        System.err.println("ERROR: Failed to fetch trip details for ID " + tripId + ": " + error.getMessage());
                    });

        } catch (Exception e) {
            System.err.println("Error during event processing setup: " + e.getMessage());
        }
    }

    private void fetchAndProcessWeather(String destination) {
        System.out.println("   -> Fetching real-time weather for: " + destination);

        this.weatherApiClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/data/2.5/weather")
                        .queryParam("q", destination) // Use the destination from the trip
                        .queryParam("appid", weatherApiKey) // Use the key from properties
                        .queryParam("units", "metric") // Get temperature in Celsius
                        .build())
                .retrieve()
                .bodyToMono(JsonNode.class)
                .subscribe(weatherResponse -> {
                    // Process the actual weather data from the API response
                    double temp = weatherResponse.path("main").path("temp").asDouble();
                    String weatherDescription = weatherResponse.path("weather").get(0).path("description").asText();

                    System.out.printf("   -> Current Weather in %s: %.1f°C, %s%n", destination, temp, weatherDescription);

                    // Make a smart decision based on the real data
                    if (temp > 35.0) {
                        System.out.println("   -> **SMART ALERT:** Extreme Heat Warning! Consider staying hydrated and avoiding midday sun.");
                    } else if (weatherDescription.contains("rain")) {
                        System.out.println("   -> **SMART ALERT:** Rain is in the forecast. Don't forget an umbrella!");
                    } else {
                        System.out.println("   -> Weather looks good. No special alerts needed.");
                    }

                    System.out.println("=================================================");

                }, weatherError -> {
                    // This block runs if the weather API call fails
                    System.err.println("ERROR: Weather API call failed for " + destination + ". " + weatherError.getMessage());
                    System.out.println("=================================================");
                });
    }
}