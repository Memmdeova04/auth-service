package org.example.authservice.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StudentResponse {
    Long id;
    String firstName;
    String lastName;
    String fatherName;
    LocalDate birthDate;
    String birthPlace;
    String phone;
    String address;
    Long groupId;
    Double gpa;
    String email;
    Long userId;
    Integer enrollmentYear;
    String faculty;
    String specialty;
    String profileImageUrl;
}
