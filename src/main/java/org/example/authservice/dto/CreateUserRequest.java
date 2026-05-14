package org.example.authservice.dto;

import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;
import org.example.authservice.util.RoleType;

import java.time.LocalDate;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateUserRequest {
    String username;
    String email;
    String firstName;
    String lastName;
    String fatherName;
    LocalDate birthDate;
    String birthPlace;
    String phone;
    String address;
    RoleType role;
}
