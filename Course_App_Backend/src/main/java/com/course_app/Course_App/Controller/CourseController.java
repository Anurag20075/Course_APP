package com.course_app.Course_App.Controller;

import java.util.List;

import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.course_app.Course_App.DTO.*;
import com.course_app.Course_App.Service.CourseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @GetMapping("")
    public ResponseEntity<List<CourseResponse>> getCourses() {
        return ResponseEntity.ok(courseService.getCourses());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CourseResponse> getCourse(@PathVariable Long id) {
        return ResponseEntity.ok(courseService.getCourse(id));
    }

    @PostMapping("/add")
    public ResponseEntity<CourseResponse> addCourse(@Valid @RequestBody CreateCourseRequest course,
            Principal principal) {
        return ResponseEntity.ok(courseService.addCourse(course, principal));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteCourse(@PathVariable Long id, Principal principal) {
        courseService.deleteCourse(id, principal);
        return ResponseEntity.ok("Course deleted successfully");
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<CourseResponse> updateCourse(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest course,
            Principal principal) {
        return ResponseEntity.ok(courseService.updateCourse(id, course, principal));
    }

    @GetMapping("/search")
    public ResponseEntity<List<CourseResponse>> searchCourses(@RequestParam String query) {
        return ResponseEntity.ok(courseService.searchCourses(query));
    }
}