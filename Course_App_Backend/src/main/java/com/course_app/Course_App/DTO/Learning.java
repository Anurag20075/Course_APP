package com.course_app.Course_App.DTO;

import com.course_app.Course_App.Entity.EnrollmentStatus;
import java.time.LocalDateTime;
import java.util.List;

public final class Learning {
    private Learning() {}

    public record Progress(long completedLessons, long totalLessons, int percentage) {
        public static Progress of(long done, long total) {
            // Only a fully completed course should display 100%.
            return new Progress(done, total, total == 0 ? 0 : (int) (100L * done / total));
        }
    }

    public record Enrollment(Long enrollmentId, Long courseId, String title, String instructor,
                             EnrollmentStatus status, LocalDateTime enrolledAt, LocalDateTime completedAt,
                             Progress progress) {}
    public record LessonView(Long id, String title, String description, String videoId, int position,
                             boolean completed, LocalDateTime completedAt) {}
    public record ModuleView(Long id, String title, int position, List<LessonView> lessons) {}
    public record CourseView(Enrollment enrollment, String description, List<ModuleView> modules,
                             Long nextLessonId) {}
    public record Student(Long studentId, String username, EnrollmentStatus status, LocalDateTime enrolledAt,
                          Progress progress) {}
}
