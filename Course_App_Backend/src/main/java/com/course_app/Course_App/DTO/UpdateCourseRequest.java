package com.course_app.Course_App.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.course_app.Course_App.Entity.CourseStatus;

// Legacy instructor text is accepted for compatibility and never establishes ownership.
public record UpdateCourseRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 16000) String description,
        String instructor,
        @Size(max = 2048) String videoUrl,
        CourseStatus status) {
}
