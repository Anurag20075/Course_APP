package com.course_app.Course_App.DTO;

import com.course_app.Course_App.Entity.CourseStatus;

public record CourseResponse(Long id, String title, String description, String instructor,
                             String videoUrl, CourseStatus status) {
}
