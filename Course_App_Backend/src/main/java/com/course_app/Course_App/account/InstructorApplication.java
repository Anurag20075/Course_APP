package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.UserEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "instructor_applications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InstructorApplication {
    public enum Status { PENDING, APPROVED, REJECTED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id", updatable = false)
    private UserEntity applicant;

    @Column(length = 2000, nullable = false, updatable = false)
    private String motivation;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 16, nullable = false)
    private Status status = Status.PENDING;

    @Column(updatable = false, nullable = false)
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private UserEntity reviewer;

    @Column(length = 500)
    private String feedback;

    InstructorApplication(UserEntity applicant, String motivation) {
        this.applicant = applicant;
        this.motivation = motivation;
        submittedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    void review(UserEntity reviewer, AccountDto.Review review) {
        if (status != Status.PENDING) throw new IllegalStateException();
        status = review.decision() == AccountDto.Decision.APPROVED ? Status.APPROVED : Status.REJECTED;
        this.reviewer = reviewer;
        feedback = review.feedback();
        reviewedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
