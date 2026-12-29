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
    @Size(max = 72)
    private String password;

    @AssertTrue
    public boolean isPasswordWithinBcryptLimit() {
        return password == null || (password.length() <= 72
                && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72);
    }
}
