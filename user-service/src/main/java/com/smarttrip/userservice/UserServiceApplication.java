package com.smarttrip.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * USER SERVICE - Authentication & User Management Microservice
 *
 * Technical Details:
 * ================
 * Port: 8081
 * Database: PostgreSQL (smarttrip_db)
 * Security: Spring Security + BCrypt password hashing
 * JWT Secret: Shared with API Gateway (Base64 encoded)
 * JWT Expiration: 10 hours
 *
 * Architecture Role:
 * ==================
 * This service handles all user-related operations including:
 * - User registration with encrypted password storage
 * - User authentication and JWT token generation
 * - User profile retrieval
 *
 * API Endpoints:
 * ==============
 * PUBLIC (No JWT required):
 *   POST /api/users/register - Create new user account
 *   POST /api/users/login    - Authenticate and receive JWT
 *
 * PROTECTED (JWT required via API Gateway):
 *   GET /api/users/{id}      - Retrieve user profile
 *
 * Security Configuration:
 * =======================
 * - All endpoints permit direct access (authentication handled by API Gateway)
 * - Passwords stored using BCrypt with auto-generated salt
 * - JWT tokens contain user email as subject
 *
 * Database Schema:
 * ================
 * Table: users
 * Columns:
 *   - id (BIGSERIAL PRIMARY KEY)
 *   - name (VARCHAR)
 *   - email (VARCHAR UNIQUE NOT NULL)
 *   - password (VARCHAR NOT NULL) - BCrypt hashed
 *   - country (VARCHAR)
 *   - preferences (JSONB) - Flexible user preferences storage
 *
 * Integration Points:
 * ===================
 * - Accessed through API Gateway at /api/users/**
 * - Shares JWT secret with API Gateway for token validation
 * - Uses PostgreSQL for persistence
 *
 * @author SmartTrip Team
 * @version 1.0
 */
@SpringBootApplication
public class UserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(UserServiceApplication.class, args);
	}

}
