package com.course_app.Course_App.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.ToString;
import jakarta.validation.constraints.*;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthRequest {
    @NotBlank
    @Email
    @Size(max = 255)
    private String email;
    @ToString.Exclude
    @NotBlank
    private String password;
}