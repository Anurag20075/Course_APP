package com.course_app.Course_App.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(
        name = "uk_enrollment_student_course", columnNames = {"student_id", "course_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EnrollmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, updatable = false)
    private UserEntity student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false, updatable = false)
    private CourseEntity course;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @CreationTimestamp
    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private LocalDateTime enrolledAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public EnrollmentEntity(UserEntity student, CourseEntity course) {
        this.student = student;
        this.course = course;
    }

    public void complete(LocalDateTime time) {
        if (status != EnrollmentStatus.ACTIVE) throw new IllegalStateException();
        status = EnrollmentStatus.COMPLETED;
        completedAt = time;
    }

    public void cancel() {
        if (status != EnrollmentStatus.ACTIVE) throw new IllegalStateException();
        status = EnrollmentStatus.CANCELLED;
    }

    public void reactivate() {
        if (status != EnrollmentStatus.CANCELLED) throw new IllegalStateException();
        status = EnrollmentStatus.ACTIVE;
    }
}
