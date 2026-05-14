package org.example.authservice.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateStudentRequest {
    Long userId;
    Long groupId;
    Integer enrollmentYear;
    String faculty;
    String specialty;
}