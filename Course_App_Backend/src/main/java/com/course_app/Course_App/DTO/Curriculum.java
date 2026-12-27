package com.course_app.Course_App.DTO;

import jakarta.validation.constraints.*;

public final class Curriculum {
    private Curriculum() {}

    public record ModuleRequest(@NotBlank @Size(max = 255) String title, @Positive Integer position) {}
    public record ModuleResponse(Long id, String title, int position) {}
    public record LessonRequest(@NotBlank @Size(max = 255) String title,
                                @Size(max = 16000) String description,
                                @NotBlank @Size(max = 2048) String videoUrl,
                                @Positive Integer position) {}
    public record LessonResponse(Long id, String title, String description, String videoId, int position) {}
}
