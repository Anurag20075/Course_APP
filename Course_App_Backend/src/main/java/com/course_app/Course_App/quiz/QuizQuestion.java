package com.course_app.Course_App.quiz;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "quiz_questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizQuestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", updatable = false)
    private Quiz quiz;

    @Column(length = 2000)
    private String prompt;

    private int correctIndex;

    @ElementCollection
    @CollectionTable(name = "quiz_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "option_index")
    @Column(name = "option_text", length = 500, nullable = false)
    @BatchSize(size = 100)
    private List<String> options = new ArrayList<>();

    QuizQuestion(Quiz quiz, QuizDto.QuestionInput input) {
        this.quiz = quiz;
        prompt = input.prompt().strip();
        correctIndex = input.correctIndex();
        input.options().forEach(option -> options.add(option.strip()));
    }
}
