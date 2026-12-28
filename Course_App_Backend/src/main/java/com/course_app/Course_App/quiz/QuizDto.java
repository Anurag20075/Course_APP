package com.course_app.Course_App.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public final class QuizDto {
    private QuizDto() {}

    public record Draft(@NotBlank @Size(max = 255) String title,
                        @NotNull @Min(1) @Max(100) Integer passPercentage,
                        @NotNull @Min(1) @Max(100) Integer maxAttempts,
                        @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid QuestionInput> questions) {}

    public record QuestionInput(@NotBlank @Size(max = 2000) String prompt,
                                @NotNull @Size(min = 2, max = 10) List<@NotBlank @Size(max = 500) String> options,
                                @NotNull @PositiveOrZero Integer correctIndex) {}

    public record Submission(@NotNull @Positive Integer attemptNumber,
                             @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid Choice> answers) {}
    public record Choice(@NotNull @Positive Long questionId, @NotNull @PositiveOrZero Integer optionIndex) {}

    public record Summary(Long id, String title, Quiz.Status status, int passPercentage, int maxAttempts) {}
    public record Editor(Summary quiz, List<QuestionInput> questions) {}
    public record QuestionView(Long id, String prompt, List<String> options) {}
    public record Paper(Summary quiz, List<QuestionView> questions, int attemptsUsed) {}
    public record Result(Long attemptId, int attemptNumber, int correct, int total, int percentage,
                         boolean passed, LocalDateTime submittedAt) {}
    public record StudentResult(Long studentId, String username, Result result) {}
}
