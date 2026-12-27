package com.course_app.Course_App.DTO;

import com.course_app.Course_App.Entity.EnrollmentStatus;
import java.time.LocalDateTime;
import java.util.List;

public final class Learning {
    private Learning() {}

    public record Enrollment(Long enrollmentId, Long courseId, String title, String instructor,
                             EnrollmentStatus status, LocalDateTime enrolledAt, LocalDateTime completedAt) {}
    public record ModuleView(Long id, String title, int position, List<Curriculum.LessonResponse> lessons) {}
    public record CourseView(Enrollment enrollment, String description, List<ModuleView> modules) {}
    public record Student(Long studentId, String username, EnrollmentStatus status, LocalDateTime enrolledAt) {}
}
