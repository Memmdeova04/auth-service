package org.example.authservice.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateStudentProfileRequest {
    String firstName;
    String lastName;
    String fatherName;
    LocalDate birthDate;
    String birthPlace;
    String phone;
    String address;
    String profileImageUrl;
    Integer enrollmentYear;
    String faculty;
    String specialty;
}