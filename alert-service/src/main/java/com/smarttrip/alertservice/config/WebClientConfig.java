package com.smarttrip.alertservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient.Builder aiPlannerClientBuilder() {
        // Base URL is the API Gateway port
        return WebClient.builder().baseUrl("http://localhost:8080");
    }
}