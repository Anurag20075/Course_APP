package com.course_app.Course_App.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lesson_progress", uniqueConstraints = @UniqueConstraint(
        name = "uk_progress_enrollment_lesson", columnNames = {"enrollment_id", "lesson_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonProgressEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false, updatable = false)
    private EnrollmentEntity enrollment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false, updatable = false)
    private LessonEntity lesson;

    @Column(name = "course_id", nullable = false, updatable = false)
    private Long courseId;

    @Column(name = "completed_at", nullable = false, updatable = false)
    private LocalDateTime completedAt;

    public LessonProgressEntity(EnrollmentEntity enrollment, LessonEntity lesson, LocalDateTime time) {
        this.enrollment = enrollment;
        this.lesson = lesson;
        this.courseId = enrollment.getCourse().getId();
        this.completedAt = time;
    }
}
