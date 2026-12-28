package com.course_app.Course_App.quiz;

import com.course_app.Course_App.quiz.QuizDto.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class QuizController {
    private static final String MANAGE = "/instructor/courses/{courseId}/quizzes";
    private static final String LEARN = "/my-learning/{courseId}/quizzes";
    private final QuizService service;

    @GetMapping(MANAGE)
    public List<Summary> manage(@PathVariable Long courseId, Principal principal) {
        return service.manage(courseId, principal);
    }

    @PostMapping(MANAGE)
    @ResponseStatus(HttpStatus.CREATED)
    public Summary create(@PathVariable Long courseId, @Valid @RequestBody Draft draft, Principal principal) {
        return service.save(courseId, null, draft, principal);
    }

    @GetMapping(MANAGE + "/{id}")
    public Editor inspect(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.inspect(courseId, id, principal);
    }

    @PutMapping(MANAGE + "/{id}")
    public Summary edit(@PathVariable Long courseId, @PathVariable Long id,
                        @Valid @RequestBody Draft draft, Principal principal) {
        return service.save(courseId, id, draft, principal);
    }

    @PutMapping(MANAGE + "/{id}/publish")
    public Summary publish(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.changeStatus(courseId, id, Quiz.Status.PUBLISHED, principal);
    }

    @PutMapping(MANAGE + "/{id}/archive")
    public Summary archive(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.changeStatus(courseId, id, Quiz.Status.ARCHIVED, principal);
    }

    @GetMapping(MANAGE + "/{id}/results")
    public List<StudentResult> results(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.results(courseId, id, principal);
    }

    @GetMapping(LEARN)
    public List<Summary> available(@PathVariable Long courseId, Principal principal) {
        return service.available(courseId, principal);
    }

    @GetMapping(LEARN + "/{id}")
    public Paper paper(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.paper(courseId, id, principal);
    }

    @PostMapping(LEARN + "/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public Result submit(@PathVariable Long courseId, @PathVariable Long id,
                         @Valid @RequestBody Submission submission, Principal principal) {
        return service.submit(courseId, id, submission, principal);
    }

    @GetMapping(LEARN + "/{id}/attempts")
    public List<Result> history(@PathVariable Long courseId, @PathVariable Long id, Principal principal) {
        return service.history(courseId, id, principal);
    }
}
