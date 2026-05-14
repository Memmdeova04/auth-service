package org.example.authservice.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TeacherResponse {
    Long id;
    String firstName;
    String lastName;
    String fatherName;
    LocalDate birthDate;
    String birthPlace;
    String email;
    String phone;
    String profileImageUrl;
    String bio;
    String school;
    String university;
    String masterUniversity;
    String degree;
    String workExperience;
    String articles;
    String specialization;
}
