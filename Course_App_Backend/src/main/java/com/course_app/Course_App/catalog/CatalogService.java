package com.course_app.Course_App.catalog;

import com.course_app.Course_App.Entity.CourseStatus;
import com.course_app.Course_App.account.AccountDto.Results;
import com.course_app.Course_App.catalog.CatalogDto.*;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.certificate.CertificateRepository;
import com.course_app.Course_App.exception.CourseNotFoundException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {
    private final CourseRepo courses;
    private final UserRepository users;
    private final CertificateRepository certificates;

    public Results<ManagedCourse> mine(CourseStatus status, String q, int page, int size, Principal principal) {
        var owner = actor(principal, Role.INSTRUCTOR);
        return Results.of(courses.managedCourses(owner.getId(), status, term(q), page(page, size)));
    }

    public ManagedCourse detail(Long id, Principal principal) {
        var user = actor(principal, Role.INSTRUCTOR, Role.ADMIN);
        Long owner = user.getRole() == Role.ADMIN ? null : user.getId();
        return courses.managedCourse(id, owner).orElseThrow(() -> new CourseNotFoundException(id));
    }

    public Dashboard dashboard(Principal principal) {
        return courses.instructorDashboard(actor(principal, Role.INSTRUCTOR).getId());
    }

    public Results<ManagedCourse> all(Long instructorId, CourseStatus status, String q,
                                      int page, int size, Principal principal) {
        actor(principal, Role.ADMIN);
        return Results.of(courses.managedCourses(filterId(instructorId), status, term(q), page(page, size)));
    }

    public Results<Credential> certificates(Long courseId, CertificateStatus status, String q,
                                            int page, int size, Principal principal) {
        actor(principal, Role.ADMIN);
        Boolean revoked = status == null ? null : status == CertificateStatus.REVOKED;
        return Results.of(certificates.search(filterId(courseId), revoked, term(q), page(page, size))
                .map(c -> new Credential(c.getVerificationCode(), c.getRecipient(), c.getCourseTitle(),
                        c.getIssuedAt(), c.getRevokedAt() == null ? CertificateStatus.VALID : CertificateStatus.REVOKED)));
    }

    public Preview preview(Long id) {
        var rows = courses.publishedOutline(id);
        if (rows.isEmpty()) throw new CourseNotFoundException(id);
        var sections = new ArrayList<Section>();
        int lessons = 0;
        // Left joins preserve a published course without modules and modules without lessons.
        for (var row : rows) {
            if (row.moduleId() == null) continue;
            if (sections.isEmpty() || !sections.getLast().id().equals(row.moduleId())) {
                sections.add(new Section(row.moduleId(), row.moduleTitle(), row.modulePosition(), new ArrayList<>()));
            }
            if (row.lessonId() != null) {
                sections.getLast().lessons().add(new Lesson(row.lessonId(), row.lessonTitle(), row.lessonPosition()));
                lessons++;
            }
        }
        return new Preview(id, sections.size(), lessons, sections);
    }

    private UserEntity actor(Principal principal, Role... allowed) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        return users.findByEmail(principal.getName())
                .filter(u -> !u.isSuspended() && List.of(allowed).contains(u.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Access denied"));
    }

    private PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return PageRequest.of(page, size, Sort.by("id").descending());
    }

    private String term(String q) {
        if (q.length() > 255) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search term too long");
        return q.strip();
    }

    private Long filterId(Long id) {
        if (id != null && id <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filter ID");
        return id;
    }
}
