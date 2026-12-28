package com.course_app.Course_App.quiz;

import com.course_app.Course_App.Entity.EnrollmentEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "quiz_attempts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", updatable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", updatable = false)
    private EnrollmentEntity enrollment;

    private Long courseId;
    private int attemptNumber;
    private int correctCount;
    private int totalQuestions;

    @CreationTimestamp
    private LocalDateTime submittedAt;

    @Embeddable
    public record Answer(Long quizId, int optionIndex) {}

    @ElementCollection
    @CollectionTable(name = "quiz_answers", joinColumns = @JoinColumn(name = "attempt_id"))
    @MapKeyColumn(name = "question_id")
    private Map<Long, Answer> answers = new HashMap<>();

    QuizAttempt(Quiz quiz, EnrollmentEntity enrollment, QuizDto.Submission submission, int correct) {
        this.quiz = quiz;
        this.enrollment = enrollment;
        courseId = enrollment.getCourse().getId();
        attemptNumber = submission.attemptNumber();
        correctCount = correct;
        totalQuestions = quiz.getQuestions().size();
        for (var choice : submission.answers()) {
            answers.put(choice.questionId(), new Answer(quiz.getId(), choice.optionIndex()));
        }
    }
}
