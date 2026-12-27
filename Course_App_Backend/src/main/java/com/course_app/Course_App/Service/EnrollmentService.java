package com.course_app.Course_App.Service;

import com.course_app.Course_App.DTO.Curriculum.LessonResponse;
import com.course_app.Course_App.DTO.Learning.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.*;
import com.course_app.Course_App.exception.CourseNotFoundException;
import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {
    private final UserRepository users;
    private final CourseRepo courses;
    private final EnrollmentRepository enrollments;
    private final ModuleRepository modules;
    private final LessonRepository lessons;

    // Enrollment changes and publication changes lock the same course before reading membership.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Enrollment enroll(Long courseId, Principal principal) {
        var student = student(principal);
        var course = courses.findForUpdateById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        var existing = enrollments.findByStudentIdAndCourseId(student.getId(), courseId);
        if (existing.isEmpty()) {
            return summary(enrollments.saveAndFlush(new EnrollmentEntity(student, course)));
        }
        var enrollment = existing.get();
        if (enrollment.getStatus() != EnrollmentStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already enrolled");
        }
        enrollment.reactivate();
        return summary(enrollment);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(Long courseId, Principal principal) {
        var student = student(principal);
        courses.findForUpdateById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        var enrollment = membership(student, courseId);
        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Completed enrollment cannot be cancelled");
        }
        enrollment.cancel();
    }

    public List<Enrollment> myLearning(Principal principal) {
        var student = student(principal);
        return enrollments.findByStudentIdAndStatusNotAndCourseStatusOrderByEnrolledAtDescIdDesc(
                student.getId(), EnrollmentStatus.CANCELLED, CourseStatus.PUBLISHED)
                .stream().map(this::summary).toList();
    }

    public CourseView course(Long courseId, Principal principal) {
        var enrollment = membership(student(principal), courseId);
        var course = enrollment.getCourse();
        if (course.getStatus() != CourseStatus.PUBLISHED) throw new CourseNotFoundException(courseId);
        var byModule = lessons.findByCourseIdOrderByPositionAsc(courseId).stream()
                .collect(Collectors.groupingBy(l -> l.getModule().getId(),
                        Collectors.mapping(l -> new LessonResponse(l.getId(), l.getTitle(), l.getDescription(),
                                l.getVideoId(), l.getPosition()), Collectors.toList())));
        var curriculum = modules.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(m -> new ModuleView(m.getId(), m.getTitle(), m.getPosition(),
                        byModule.getOrDefault(m.getId(), List.of()))).toList();
        return new CourseView(summary(enrollment), course.getDescription(), curriculum);
    }

    public List<Student> roster(Long courseId, Principal principal) {
        var actor = account(principal);
        var course = courses.findById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        if (actor.getRole() != Role.ADMIN && (actor.getRole() != Role.INSTRUCTOR
                || !actor.getId().equals(course.getInstructor().getId()))) {
            throw new AccessDeniedException("Course owner required");
        }
        return enrollments.findByCourseIdAndStatusNotOrderByIdAsc(courseId, EnrollmentStatus.CANCELLED)
                .stream().map(e -> new Student(e.getStudent().getId(), e.getStudent().getUsername(),
                        e.getStatus(), e.getEnrolledAt())).toList();
    }

    private EnrollmentEntity membership(UserEntity student, Long courseId) {
        return enrollments.findByStudentIdAndCourseId(student.getId(), courseId)
                .filter(e -> e.getStatus() != EnrollmentStatus.CANCELLED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));
    }

    private UserEntity account(Principal principal) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        return users.findByEmail(principal.getName()).orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    private UserEntity student(Principal principal) {
        var user = account(principal);
        if (user.getRole() != Role.STUDENT) throw new AccessDeniedException("Student required");
        return user;
    }

    private Enrollment summary(EnrollmentEntity enrollment) {
        var course = enrollment.getCourse();
        return new Enrollment(enrollment.getId(), course.getId(), course.getTitle(),
                course.getInstructor().getUsername(), enrollment.getStatus(),
                enrollment.getEnrolledAt(), enrollment.getCompletedAt());
    }
}
