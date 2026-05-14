package org.example.authservice.repository;

import org.example.authservice.entity.User;
import org.example.authservice.util.RoleType;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<User> findByResetToken(String resetToken);
    long countByRole(RoleType role);
    Page<User> findAll(Pageable pageable);
}
