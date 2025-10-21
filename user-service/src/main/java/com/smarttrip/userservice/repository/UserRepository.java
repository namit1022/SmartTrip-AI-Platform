package com.smarttrip.userservice.repository;

import com.smarttrip.userservice.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

// We extend JpaRepository, telling it we are working with the `User` entity,
// and the type of its primary key is `Long`.
public interface UserRepository extends JpaRepository<User, Long> {

    // Spring Data JPA is smart. By simply defining a method with this name,
    // it will automatically generate a query to find a user by their email address.
    Optional<User> findByEmail(String email);
}