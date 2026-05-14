package org.example.authservice.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.example.authservice.util.RoleType;

import java.time.LocalDate;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User extends BaseEntity {
    @Column(unique = true, nullable = false, length = 50)
    String username;

    @Column(nullable = false, length = 255)
    String password;

    @Column(unique = true, nullable = false, length = 100)
    String email;

    @Column(length = 50)
    String firstName;

    @Column(length = 50)
    String lastName;

    @Column(length = 50)
    String fatherName;

    @Column
    LocalDate birthDate;

    @Column(length = 100)
    String birthPlace;

    @Column(length = 20)
    String phone;

    @Column(length = 200)
    String address;

    @Column(columnDefinition = "TEXT")
    String profileImageUrl;

    boolean active = true;
    boolean passwordResetRequired = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    RoleType role;

    @Column(name = "reset_token")
    String resetToken;

    @Column(name = "reset_token_expiry")
    Long resetTokenExpiry;
}