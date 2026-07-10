package com.course_app.Course_App.Controller;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.course_app.Course_App.DTO.ApiResponse;
import com.course_app.Course_App.DTO.AuthRequest;
import com.course_app.Course_App.DTO.LoginResponse;
import com.course_app.Course_App.DTO.RegisterReq;
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.Service.MyUserDetailsService;
import com.course_app.Course_App.exception.EmailAlreadyExistsException;
import com.course_app.Course_App.utils.JwtUtils;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private MyUserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody AuthRequest authRequest) {

        // Authenticate user
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        authRequest.getEmail(),
                        authRequest.getPassword()));

        // Load user details
        UserDetails userDetails = userDetailsService.loadUserByUsername(authRequest.getEmail());

        // Generate JWT
        String token = jwtUtils.generateToken(userDetails);

        // Fetch user from database
        UserEntity user = userRepository.findByEmail(authRequest.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Build response object
        LoginResponse loginResponse = new LoginResponse(
                token,
                user.getEmail(),
                user.getRole());

        ApiResponse<LoginResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                "Login Successful",
                loginResponse,
                true);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> registerUser(@RequestBody RegisterReq request) {

        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        // Create new UserEntity from request
        UserEntity user = new UserEntity();
        user.setEmail(request.getEmail());

        // Encrypt password
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Validate and set role
        if (request.getRole() == null || request.getRole().trim().isEmpty()) {
            user.setRole("STUDENT");
        } else {
            String role = request.getRole().trim().toUpperCase();

            if (!role.equals("STUDENT")
                    && !role.equals("INSTRUCTOR")
                    && !role.equals("ADMIN")) {

                ApiResponse<Void> response = new ApiResponse<>(
                        LocalDateTime.now(),
                        "Invalid role! Choose STUDENT, INSTRUCTOR or ADMIN.",
                        null,
                        false);

                return ResponseEntity.badRequest().body(response);
            }

            user.setRole(role);
        }

        // Save user
        userRepository.save(user);

        ApiResponse<Void> response = new ApiResponse<>(
                LocalDateTime.now(),
                "User registered successfully.",
                null,
                true);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}