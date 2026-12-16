package com.bikeandbids.auth.repository;

import com.bikeandbids.auth.model.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByKeycloakSub(String keycloakSub);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByPhoneAndIdNot(String phone, Long id);
}
