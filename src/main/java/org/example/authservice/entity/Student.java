package org.example.authservice.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "students")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Student extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    User user;

    @Column(name = "group_id")
    Long groupId;

    Double gpa = 0.0;

    @Column(name = "enrollment_year")
    Integer enrollmentYear;

    @Column(length = 100)
    String faculty;

    @Column(length = 100)
    String specialty;
}