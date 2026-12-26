package com.course_app.Course_App.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.ToString;
import jakarta.validation.constraints.*;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegisterReq {

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;
    @ToString.Exclude
    @NotBlank
    @Size(min = 8, max = 72)
    private String password;
    @Pattern(regexp = "(?i)\\s*(STUDENT)?\\s*")
    private String role;

    @NotBlank
    @Size(max = 255)
    private String username;

    @AssertTrue
    public boolean isPasswordWithinBcryptLimit() {
        return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }
}
