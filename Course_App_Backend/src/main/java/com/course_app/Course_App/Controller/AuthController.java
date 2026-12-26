package com.course_app.Course_App.Controller;

import jakarta.validation.Valid;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.course_app.Course_App.DTO.ApiResponse;
import com.course_app.Course_App.DTO.AuthRequest;
import com.course_app.Course_App.DTO.LoginResponse;
import com.course_app.Course_App.DTO.RegisterReq;
import com.course_app.Course_App.Service.UserService;
import com.course_app.Course_App.utils.JwtUtils;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserService userService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody AuthRequest authRequest) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        authRequest.getEmail(),
                        authRequest.getPassword()));

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtUtils.generateToken(userDetails);
        String role = userDetails.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(name -> name.startsWith("ROLE_"))
                .findFirst().orElseThrow().substring("ROLE_".length());

        LoginResponse loginResponse = new LoginResponse(
                token,
                userDetails.getUsername(),
                role);

        ApiResponse<LoginResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                "Login Successful",
                loginResponse,
                true);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> registerUser(@Valid @RequestBody RegisterReq request) {
        userService.registerUser(request);

        ApiResponse<Void> response = new ApiResponse<>(
                LocalDateTime.now(),
                "User registered successfully.",
                null,
                true);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}