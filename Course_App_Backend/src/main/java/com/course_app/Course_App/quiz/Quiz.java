package com.course_app.Course_App.quiz;

import com.course_app.Course_App.Entity.CourseEntity;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quizzes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Quiz {
    public enum Status { DRAFT, PUBLISHED, ARCHIVED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", updatable = false)
    private CourseEntity course;

    private String title;
    private int passPercentage;
    private int maxAttempts;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Status status = Status.DRAFT;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.PERSIST, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<QuizQuestion> questions = new ArrayList<>();

    Quiz(CourseEntity course, QuizDto.Draft draft) {
        this.course = course;
        replace(draft);
    }

    void replace(QuizDto.Draft draft) {
        if (status != Status.DRAFT) throw new IllegalStateException();
        title = draft.title().strip();
        passPercentage = draft.passPercentage();
        maxAttempts = draft.maxAttempts();
        questions.clear();
        draft.questions().forEach(input -> questions.add(new QuizQuestion(this, input)));
    }

    void publish() {
        status = Status.PUBLISHED;
    }

    void archive() {
        status = Status.ARCHIVED;
    }
}
