package com.course_app.Course_App.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponse {

    @lombok.ToString.Exclude
    private String token;
    private String email;
    private String role;

}
