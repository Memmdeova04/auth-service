package org.example.authservice.repository;

import org.example.authservice.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    List<Student> findAllByGroupId(Long groupId);
    Optional<Student> findByUserId(Long userId);
}
