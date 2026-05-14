package org.example.authservice.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.authservice.client.AcademicServiceClient;
import org.example.authservice.dto.*;
import org.example.authservice.entity.Student;
import org.example.authservice.entity.Teacher;
import org.example.authservice.entity.User;
import org.example.authservice.exception.*;
import org.example.authservice.mapper.StudentMapper;
import org.example.authservice.mapper.TeacherMapper;
import org.example.authservice.mapper.UserMapper;
import org.example.authservice.repository.StudentRepository;
import org.example.authservice.repository.TeacherRepository;
import org.example.authservice.repository.UserRepository;
import org.example.authservice.security.JwtUtil;
import org.example.authservice.util.RoleType;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;


import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;
    private final TeacherMapper teacherMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final AcademicServiceClient academicServiceClient;

    public void logout(String token) {
        var claims = jwtUtil.parseToken(token);
        String jti = claims.getId();
        Long userId = Long.valueOf(claims.getSubject());
        long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();

        redisTemplate.opsForValue().set("blacklist:" + jti, "true", Duration.ofMillis(expiration));
        redisTemplate.delete("rt:" + userId);
    }


    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı!"));

        if (!user.isActive()) {
            throw new AccountDeactivatedException("Hesabınız deaktiv edilib. Adminlə əlaqə saxlayın.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("İstifadəçi adı və ya şifrə yanlışdır.");
        }

        if (user.isPasswordResetRequired()) {
            String tempToken = jwtUtil.generateTempToken(user);
            return new LoginResponse(tempToken, null, true, user.getRole().name());
        }

        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        redisTemplate.opsForValue().set("rt:" + user.getId(), refreshToken, Duration.ofDays(7));
        return new LoginResponse(accessToken, refreshToken, false, user.getRole().name());
    }


    @Transactional
    public void changePassword(ChangePasswordRequest request, Long currentUserId) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı!"));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Köhnə şifrə yanlışdır.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetRequired(false);
        userRepository.save(user);
    }

    @Transactional
    public void resendOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Bu email ilə istifadəçi tapılmadı."));

        if (!user.isPasswordResetRequired()) {
            throw new InvalidOperationException("Bu istifadəçi artıq şifrəsini təyin edib.");
        }


        redisTemplate.delete("otp:" + user.getId());


        String otp = String.format("%06d", new Random().nextInt(999999));


        redisTemplate.opsForValue().set(
                "otp:" + user.getId(),
                otp,
                Duration.ofMinutes(5)
        );


        Map<String, String> event = new HashMap<>();
        event.put("email", user.getEmail());
        event.put("otp", otp);
        event.put("type", "RESEND_OTP");
        kafkaTemplate.send("email-notifications", event);

        log.info("OTP yenidən göndərildi - email: {}", email);
    }

    @Transactional
    public LoginResponse verifyOtpAndSetPassword(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));


        Object storedOtp = redisTemplate.opsForValue().get("otp:" + user.getId());

        if (storedOtp == null) {
            throw new InvalidTokenException("OTP-nin vaxtı keçib. Yenidən müraciət edin.");
        }

        if (!storedOtp.toString().equals(request.getOtp())) {
            throw new InvalidTokenException("OTP yanlışdır.");
        }


        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetRequired(false);
        user.setActive(true);
        userRepository.save(user);


        redisTemplate.delete("otp:" + user.getId());


        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);
        redisTemplate.opsForValue().set("rt:" + user.getId(), refreshToken, Duration.ofDays(7));

        return new LoginResponse(accessToken, refreshToken, false, user.getRole().name());
    }
    public List<TeacherResponse> getAllTeachers() {
        return teacherRepository.findAll()
                .stream()
                .map(teacherMapper::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new UserNotFoundException("Bu email ilə istifadəçi tapılmadı."));


        String resetToken = UUID.randomUUID().toString();

        user.setResetToken(resetToken);
        user.setResetTokenExpiry(System.currentTimeMillis() + 3600000);
        userRepository.save(user);


        Map<String, String> event = new HashMap<>();
        event.put("email", user.getEmail());
        event.put("token", resetToken);
        event.put("type", "PASSWORD_RESET");
        kafkaTemplate.send("email-notifications", event);
    }


    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.getToken())
                .orElseThrow(() -> new InvalidTokenException("Yanlış və ya vaxtı keçmiş token."));

        if (user.getResetTokenExpiry() < System.currentTimeMillis()) {
            throw new InvalidTokenException("Tokenin vaxtı keçib.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetRequired(false);
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
    }


    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Bu istifadəçi adı artıq mövcuddur.");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Bu email artıq qeydiyyatdan keçib.");
        }


        String otp = String.format("%06d", new Random().nextInt(999999));

        String tempPassword = generateRandomPassword(8);
        String encodedPassword = passwordEncoder.encode(tempPassword);

        User user = userMapper.mapToEntity(request);
        user.setPassword(encodedPassword);
        user.setActive(true);
        user.setPasswordResetRequired(true);
        user = userRepository.save(user);

        redisTemplate.opsForValue().set(
                "otp:" + user.getId(),
                otp,
                Duration.ofMinutes(5)
        );


        Map<String, String> event = new HashMap<>();
        event.put("email", user.getEmail());
        event.put("otp", otp);
        event.put("type", "WELCOME_NEW_USER");
        kafkaTemplate.send("email-notifications", event);

        return userMapper.mapToResponse(user);
    }


    @Transactional
    public StudentResponse createStudent(CreateStudentRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (user.getRole() != RoleType.STUDENT) {
            throw new RuntimeException("Bu istifadəçi student rolunda deyil.");
        }

        Student student = new Student();
        student.setUser(user);
        student.setGroupId(request.getGroupId());
        student.setGpa(0.0);
        student.setEnrollmentYear(request.getEnrollmentYear());
        student.setFaculty(request.getFaculty());
        student.setSpecialty(request.getSpecialty());
        student = studentRepository.save(student);

        return studentMapper.mapToResponse(student);
    }


    @Transactional
    public TeacherResponse createTeacher(CreateTeacherRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (user.getRole() != RoleType.TEACHER) {
            throw new RuntimeException("Bu istifadəçi teacher rolunda deyil.");
        }

        Teacher teacher = new Teacher();
        teacher.setUser(user);
        teacher = teacherRepository.save(teacher);

        return teacherMapper.mapToResponse(teacher);
    }


    public UserResponse getUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));
        return userMapper.mapToResponse(user);
    }

    public StudentResponse getStudent(Long id) {
        Student student = studentRepository.findByUserId(id)
                .orElseGet(() -> studentRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Student tapılmadı.")));
        return studentMapper.mapToResponse(student);
    }

    public TeacherResponse getTeacher(Long id) {

        Teacher teacher = teacherRepository.findByUserId(id)
                .or(() -> teacherRepository.findById(id))
                .orElseThrow(() -> new TeacherNotFoundException("Müəllim tapılmadı. ID: " + id));

        return teacherMapper.mapToResponse(teacher);
    }


    @Transactional
    public void toggleActive(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));
        user.setActive(!user.isActive());
        userRepository.save(user);
        Map<String, Object> event = new HashMap<>();
        event.put("type", "USER_STATUS_CHANGED");
        event.put("userId", user.getId());
        event.put("isActive", user.isActive());
        event.put("role", user.getRole().name());

        kafkaTemplate.send("user-status-topic", event);

        log.info("İstifadəçi statusu dəyişdirildi - userId: {}, active: {}", id, user.isActive());
    }


    private String generateRandomPassword(int length) {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, length);
    }
    @Transactional
    public void updateStudentGpa(Long studentId, Double gpa) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student tapılmadı."));
        student.setGpa(gpa);
        studentRepository.save(student);
    }

    public List<StudentResponse> getStudentsByGroupId(Long groupId) {
        return studentRepository.findAllByGroupId(groupId)
                .stream()
                .map(studentMapper::mapToResponse)
                .collect(Collectors.toList());
    }
    public LoginResponse refreshToken(String refreshToken) {
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new InvalidTokenException("Refresh token yanlış və ya vaxtı keçib.");
        }

        Long userId = jwtUtil.getUserIdFromToken(refreshToken);

        Object stored = redisTemplate.opsForValue().get("rt:" + userId);
        if (stored == null || !stored.toString().equals(refreshToken)) {
            throw new InvalidTokenException("Refresh token etibarsızdır və ya artıq istifadə edilib.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (!user.isActive()) {
            throw new AccountDeactivatedException("Hesabınız deaktiv edilib.");
        }

        String newAccessToken = jwtUtil.refreshAccessToken(refreshToken, user);
        return new LoginResponse(newAccessToken, refreshToken, false, user.getRole().name());
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (request.getProfileImageUrl() != null) {
            user.setProfileImageUrl(request.getProfileImageUrl());
        }

        user = userRepository.save(user);
        return userMapper.mapToResponse(user);
    }
    public AdminStatsResponse getAdminStats() {
        long studentCount = userRepository.countByRole(RoleType.STUDENT);
        long teacherCount = userRepository.countByRole(RoleType.TEACHER);
        long subjectCount = 0;
        try {
            subjectCount = academicServiceClient.getSubjectsCount();
        } catch (Exception e) {
            log.warn("Academic servisə çatmaq mümkün olmadı: {}", e.getMessage());
        }
        return new AdminStatsResponse(studentCount, teacherCount, subjectCount);
    }
    @Transactional
    public TeacherResponse updateTeacherProfile(Long userId, UpdateTeacherProfileRequest request) {
        Teacher teacher = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Teacher tapılmadı."));

        if (request.getProfileImageUrl() != null) teacher.getUser().setProfileImageUrl(request.getProfileImageUrl()); // ← bu sətri əlavə et
        if (request.getBio() != null) teacher.setBio(request.getBio());
        if (request.getSchool() != null) teacher.setSchool(request.getSchool());
        if (request.getUniversity() != null) teacher.setUniversity(request.getUniversity());
        if (request.getMasterUniversity() != null) teacher.setMasterUniversity(request.getMasterUniversity());
        if (request.getDegree() != null) teacher.setDegree(request.getDegree());
        if (request.getWorkExperience() != null) teacher.setWorkExperience(request.getWorkExperience());
        if (request.getArticles() != null) teacher.setArticles(request.getArticles());
        if (request.getSpecialization() != null) teacher.setSpecialization(request.getSpecialization());

        teacher = teacherRepository.save(teacher);
        return teacherMapper.mapToResponse(teacher);
    }
    @Transactional
    public void deleteStudent(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (user.getRole() != RoleType.STUDENT) {
            throw new RuntimeException("Bu istifadəçi tələbə deyil.");
        }

        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Tələbə tapılmadı."));

        Long studentId = student.getId();


        Map<String, Object> event = new HashMap<>();
        event.put("type", "STUDENT_DELETED");
        event.put("studentId", studentId);
        event.put("userId", userId);
        kafkaTemplate.send("student-deleted", event);


        studentRepository.delete(student);
        userRepository.delete(user);

        log.info("Tələbə silindi - userId: {}, studentId: {}", userId, studentId);
    }
    @Transactional
    public TeacherResponse updateTeacherProfileByAdmin(Long teacherId, UpdateTeacherProfileRequest request) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new RuntimeException("Teacher tapılmadı."));

        User user = teacher.getUser();
        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getFatherName() != null) user.setFatherName(request.getFatherName());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        if (request.getBirthPlace() != null) user.setBirthPlace(request.getBirthPlace());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getProfileImageUrl() != null) user.setProfileImageUrl(request.getProfileImageUrl());
        userRepository.save(user);

        if (request.getBio() != null) teacher.setBio(request.getBio());
        if (request.getSchool() != null) teacher.setSchool(request.getSchool());
        if (request.getUniversity() != null) teacher.setUniversity(request.getUniversity());
        if (request.getMasterUniversity() != null) teacher.setMasterUniversity(request.getMasterUniversity());
        if (request.getDegree() != null) teacher.setDegree(request.getDegree());
        if (request.getWorkExperience() != null) teacher.setWorkExperience(request.getWorkExperience());
        if (request.getArticles() != null) teacher.setArticles(request.getArticles());
        if (request.getSpecialization() != null) teacher.setSpecialization(request.getSpecialization());

        teacher = teacherRepository.save(teacher);
        return teacherMapper.mapToResponse(teacher);
    }
    public Page<UserResponse> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return userRepository.findAll(pageable)
                .map(userMapper::mapToResponse);
    }
    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("İstifadəçi tapılmadı."));

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getFatherName() != null) user.setFatherName(request.getFatherName());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        if (request.getBirthPlace() != null) user.setBirthPlace(request.getBirthPlace());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getProfileImageUrl() != null) user.setProfileImageUrl(request.getProfileImageUrl());

        user = userRepository.save(user);
        return userMapper.mapToResponse(user);
    }
    @Transactional
    public StudentResponse updateStudentProfileByAdmin(Long studentId, UpdateStudentProfileRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student tapılmadı."));

        User user = student.getUser();
        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getFatherName() != null) user.setFatherName(request.getFatherName());
        if (request.getBirthDate() != null) user.setBirthDate(request.getBirthDate());
        if (request.getBirthPlace() != null) user.setBirthPlace(request.getBirthPlace());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAddress() != null) user.setAddress(request.getAddress());
        if (request.getProfileImageUrl() != null) user.setProfileImageUrl(request.getProfileImageUrl());
        userRepository.save(user);

        if (request.getEnrollmentYear() != null) student.setEnrollmentYear(request.getEnrollmentYear());
        if (request.getFaculty() != null) student.setFaculty(request.getFaculty());
        if (request.getSpecialty() != null) student.setSpecialty(request.getSpecialty());

        student = studentRepository.save(student);
        return studentMapper.mapToResponse(student);
    }
}
