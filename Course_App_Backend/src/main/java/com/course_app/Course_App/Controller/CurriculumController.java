package com.course_app.Course_App.Controller;

import com.course_app.Course_App.DTO.Curriculum.*;
import com.course_app.Course_App.Service.CurriculumService;
import java.security.Principal;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/courses/{courseId}/modules")
@RequiredArgsConstructor
public class CurriculumController {
    private final CurriculumService service;

    @GetMapping("")
    public List<ModuleResponse> modules(@PathVariable Long courseId, Principal actor) {
        return service.modules(courseId, actor);
    }

    @PostMapping("")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse createModule(@PathVariable Long courseId,
            @Valid @RequestBody ModuleRequest body, Principal actor) {
        return service.saveModule(courseId, null, body, actor);
    }

    @PutMapping("/{id}")
    public ModuleResponse updateModule(@PathVariable Long courseId,
            @PathVariable Long id, @Valid @RequestBody ModuleRequest body, Principal actor) {
        return service.saveModule(courseId, id, body, actor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long courseId,
            @PathVariable Long id, Principal actor) {
        service.deleteModule(courseId, id, actor);
    }

    @GetMapping("/{moduleId}/lessons")
    public List<LessonResponse> lessons(@PathVariable Long courseId, @PathVariable Long moduleId, Principal actor) {
        return service.lessons(courseId, moduleId, actor);
    }

    @PostMapping("/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse createLesson(@PathVariable Long courseId, @PathVariable Long moduleId,
            @Valid @RequestBody LessonRequest body, Principal actor) {
        return service.saveLesson(courseId, moduleId, null, body, actor);
    }

    @PutMapping("/{moduleId}/lessons/{id}")
    public LessonResponse updateLesson(@PathVariable Long courseId, @PathVariable Long moduleId,
            @PathVariable Long id, @Valid @RequestBody LessonRequest body, Principal actor) {
        return service.saveLesson(courseId, moduleId, id, body, actor);
    }

    @DeleteMapping("/{moduleId}/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long courseId, @PathVariable Long moduleId,
            @PathVariable Long id, Principal actor) {
        service.deleteLesson(courseId, moduleId, id, actor);
    }
}
