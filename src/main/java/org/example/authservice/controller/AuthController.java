package org.example.authservice.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.authservice.dto.*;
import org.example.authservice.service.AuthService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(
            @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest) {
        Long currentUserId = (Long) httpRequest.getAttribute("userId");
        authService.changePassword(request, currentUserId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/users")
    public ResponseEntity<UserResponse> createUser(@RequestBody CreateUserRequest request) {
        return ResponseEntity.ok(authService.createUser(request));
    }

    @PostMapping("/students")
    public ResponseEntity<StudentResponse> createStudent(@RequestBody CreateStudentRequest request) {
        return ResponseEntity.ok(authService.createStudent(request));
    }

    @PostMapping("/teachers")
    public ResponseEntity<TeacherResponse> createTeacher(@RequestBody CreateTeacherRequest request) {
        return ResponseEntity.ok(authService.createTeacher(request));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserResponse> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getUser(id));
    }

    @GetMapping("/students/{id}")
    public ResponseEntity<StudentResponse> getStudent(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getStudent(id));
    }
    @GetMapping("/admin/stats")
    public ResponseEntity<AdminStatsResponse> getAdminDashboardStats() {
        return ResponseEntity.ok(authService.getAdminStats());
    }
    @GetMapping("/users")
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(authService.getAllUsers(page, size));
    }
    @GetMapping("/teachers")
    public ResponseEntity<List<TeacherResponse>> getAllTeachers() {
        return ResponseEntity.ok(authService.getAllTeachers());
    }
    @GetMapping("/teachers/{id}")
    public ResponseEntity<TeacherResponse> getTeacher(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getTeacher(id));
    }

    @PutMapping("/users/{id}/toggle-active")
    public ResponseEntity<Void> toggleActive(@PathVariable Long id) {
        authService.toggleActive(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/students/{id}/gpa")
    public ResponseEntity<Void> updateStudentGpa(
            @PathVariable Long id,
            @RequestParam Double gpa) {
        authService.updateStudentGpa(id, gpa);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/students/group/{groupId}")
    public ResponseEntity<List<StudentResponse>> getStudentsByGroup(@PathVariable Long groupId) {
        return ResponseEntity.ok(authService.getStudentsByGroupId(groupId));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<LoginResponse> refreshToken(@RequestBody Map<String, String> request) {
        return ResponseEntity.ok(authService.refreshToken(request.get("refreshToken")));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @RequestBody UpdateProfileRequest request,
            HttpServletRequest httpRequest) {
        Long currentUserId = (Long) httpRequest.getAttribute("userId");
        return ResponseEntity.ok(authService.updateProfile(currentUserId, request));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile(HttpServletRequest httpRequest) {
        Long currentUserId = (Long) httpRequest.getAttribute("userId");
        return ResponseEntity.ok(authService.getUser(currentUserId));
    }


    @PutMapping("/teachers/profile")
    public ResponseEntity<TeacherResponse> updateTeacherProfile(
            @RequestBody UpdateTeacherProfileRequest request,
            HttpServletRequest httpRequest) {
        Long currentUserId = (Long) httpRequest.getAttribute("userId");
        return ResponseEntity.ok(authService.updateTeacherProfile(currentUserId, request));
    }


    @PutMapping("/teachers/{id}/profile")
    public ResponseEntity<TeacherResponse> updateTeacherProfileByAdmin(
            @PathVariable Long id,
            @RequestBody UpdateTeacherProfileRequest request) {
        return ResponseEntity.ok(authService.updateTeacherProfileByAdmin(id, request));
    }

    @DeleteMapping("/users/{userId}/student")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long userId) {
        authService.deleteStudent(userId);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/users/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(authService.updateUser(id, request));
    }
    @PutMapping("/students/{id}/profile")
    public ResponseEntity<StudentResponse> updateStudentProfileByAdmin(
            @PathVariable Long id,
            @RequestBody UpdateStudentProfileRequest request) {
        return ResponseEntity.ok(authService.updateStudentProfileByAdmin(id, request));
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            authService.logout(token);
        }
        return ResponseEntity.ok().build();
    }
    @PostMapping("/verify-otp")
    public ResponseEntity<LoginResponse> verifyOtp(@RequestBody VerifyOtpRequest request) {
        return ResponseEntity.ok(authService.verifyOtpAndSetPassword(request));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Void> resendOtp(@RequestBody ResendOtpRequest request) {
        authService.resendOtp(request.getEmail());
        return ResponseEntity.ok().build();
    }
}