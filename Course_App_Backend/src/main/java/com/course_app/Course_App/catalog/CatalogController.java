package com.course_app.Course_App.catalog;

import com.course_app.Course_App.Entity.CourseStatus;
import com.course_app.Course_App.account.AccountDto.Results;
import com.course_app.Course_App.catalog.CatalogDto.*;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalog;

    @GetMapping("/instructor/courses")
    public Results<ManagedCourse> mine(@RequestParam(required = false) CourseStatus status,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Principal principal) {
        return catalog.mine(status, q, page, size, principal);
    }

    @GetMapping("/instructor/courses/{id}")
    public ManagedCourse detail(@PathVariable Long id,
            Principal principal) {
        return catalog.detail(id, principal);
    }

    @GetMapping("/instructor/dashboard")
    public Dashboard dashboard(Principal principal) {
        return catalog.dashboard(principal);
    }

    @GetMapping("/admin/courses")
    public Results<ManagedCourse> all(@RequestParam(required = false) Long instructorId,
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Principal principal) {
        return catalog.all(instructorId, status, q, page, size, principal);
    }

    @GetMapping("/admin/certificates")
    public Results<Credential> certificates(@RequestParam(required = false) Long courseId,
            @RequestParam(required = false) CertificateStatus status,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Principal principal) {
        return catalog.certificates(courseId, status, q, page, size, principal);
    }

    @GetMapping("/courses/{id}/curriculum")
    public Preview preview(@PathVariable Long id) {
        return catalog.preview(id);
    }
}
