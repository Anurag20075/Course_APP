package com.course_app.Course_App.Service.ServiceImpl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.course_app.Course_App.DTO.RegisterReq;
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.Service.UserService;
import com.course_app.Course_App.exception.EmailAlreadyExistsException;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public UserEntity registerUser(RegisterReq request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Email already exists: " + request.getEmail());
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username is already taken: " + request.getUsername());
        }

        UserEntity user = new UserEntity();
        user.setEmail(request.getEmail());
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Role mapping logic
        if (request.getRole() == null || request.getRole().trim().isEmpty()) {
            user.setRole("STUDENT");
        } else {
            String role = request.getRole().trim().toUpperCase();
            if (!role.equals("STUDENT") && !role.equals("INSTRUCTOR") && !role.equals("ADMIN")) {
                throw new IllegalArgumentException("Invalid role! Choose STUDENT, INSTRUCTOR, or ADMIN.");
            }
            user.setRole(role);
        }

        return userRepository.save(user);
    }
}