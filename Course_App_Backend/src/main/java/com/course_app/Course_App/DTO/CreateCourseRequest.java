package com.course_app.Course_App.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;

// Legacy instructor text is accepted for compatibility and never establishes ownership.
public record CreateCourseRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 16000) String description,
        String instructor,
        @Size(max = 2048) String videoUrl,
        @Positive Long instructorId) {
}
