package com.course_app.Course_App.Controller;

import com.course_app.Course_App.DTO.Learning.*;
import com.course_app.Course_App.Service.EnrollmentService;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class EnrollmentController {
    private final EnrollmentService service;

    @PostMapping("/courses/{courseId}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public Enrollment enroll(@PathVariable Long courseId, Principal principal) {
        return service.enroll(courseId, principal);
    }

    @DeleteMapping("/courses/{courseId}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long courseId, Principal principal) {
        service.cancel(courseId, principal);
    }

    @GetMapping("/my-learning")
    public List<Enrollment> myLearning(Principal principal) {
        return service.myLearning(principal);
    }

    @GetMapping("/my-learning/{courseId}")
    public CourseView course(@PathVariable Long courseId, Principal principal) {
        return service.course(courseId, principal);
    }

    @PutMapping("/my-learning/{courseId}/lessons/{lessonId}/complete")
    public Enrollment complete(@PathVariable Long courseId, @PathVariable Long lessonId, Principal principal) {
        return service.completeLesson(courseId, lessonId, principal);
    }

    @GetMapping("/my-learning/{courseId}/progress")
    public Enrollment progress(@PathVariable Long courseId, Principal principal) {
        return service.progress(courseId, principal);
    }

    @GetMapping("/instructor/courses/{courseId}/students")
    public List<Student> students(@PathVariable Long courseId, Principal principal) {
        return service.roster(courseId, principal);
    }
}
