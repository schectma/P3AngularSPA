package com.p3ngSPA.backend.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.p3ngSPA.backend.models.User;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
