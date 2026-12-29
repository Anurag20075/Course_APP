package com.course_app.Course_App.catalog;

import com.course_app.Course_App.Entity.CourseStatus;
import java.time.LocalDateTime;
import java.util.List;

public final class CatalogDto {
    private CatalogDto() {}

    public record ManagedCourse(Long id, String title, String description, String videoUrl, CourseStatus status,
                                Long instructorId, String instructorName, long studentCount,
                                long moduleCount, long lessonCount) {}

    public record Dashboard(long totalCourses, long publishedCourses, long draftCourses, long uniqueStudents,
                            long activeEnrollments, long completedEnrollments, long totalLessons,
                            long totalQuizzes, long totalCertificatesIssued) {}

    public enum CertificateStatus { VALID, REVOKED }
    public record Credential(String code, String studentName, String courseTitle,
                             LocalDateTime issuedAt, CertificateStatus status) {}

    public record Preview(Long courseId, int totalModules, int totalLessons, List<Section> modules) {}
    public record Section(Long id, String title, int position, List<Lesson> lessons) {}
    public record Lesson(Long id, String title, int position) {}
}
