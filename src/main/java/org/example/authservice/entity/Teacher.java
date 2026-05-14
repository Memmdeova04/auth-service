package org.example.authservice.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "teachers")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Teacher extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    User user;

    @Column(columnDefinition = "TEXT")
    String bio;

    @Column(length = 100)
    String university;

    @Column(length = 100)
    String masterUniversity;

    @Column(length = 100)
    String school;

    @Column(length = 100)
    String degree;

    @Column(columnDefinition = "TEXT")
    String workExperience;

    @Column(columnDefinition = "TEXT")
    String articles;

    @Column(length = 100)
    String specialization;
}