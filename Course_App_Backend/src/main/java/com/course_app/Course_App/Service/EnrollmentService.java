package com.course_app.Course_App.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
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
    private final LessonProgressRepository completions;

    // Enrollment changes and publication changes lock the same course before reading membership.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Enrollment enroll(Long courseId, Principal principal) {
        var student = student(principal);
        var course = courses.findForUpdateById(courseId)
                .filter(c -> c.getStatus() == CourseStatus.PUBLISHED)
                .orElseThrow(() -> new CourseNotFoundException(courseId));
        var existing = enrollments.findByStudentIdAndCourseId(student.getId(), courseId);
        if (existing.isEmpty()) {
            if (student.getRole() != Role.STUDENT) {
                throw new AccessDeniedException("Instructors may only resume prior enrollments");
            }
            var created = enrollments.saveAndFlush(new EnrollmentEntity(student, course));
            return summary(created, progressFor(created));
        }
        var enrollment = existing.get();
        if (enrollment.getStatus() != EnrollmentStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already enrolled");
        }
        enrollment.reactivate();
        var progress = progressFor(enrollment);
        finishIfComplete(enrollment, progress, now());
        return summary(enrollment, progress);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cancel(Long courseId, Principal principal) {
        var student = student(principal);
        courses.findForUpdateById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        var enrollment = lockedMembership(student, courseId);
        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Completed enrollment cannot be cancelled");
        }
        enrollment.cancel();
    }

    public List<Enrollment> myLearning(Principal principal) {
        var student = student(principal);
        var rows = enrollments.findByStudentIdAndStatusNotAndCourseStatusOrderByEnrolledAtDescIdDesc(
                student.getId(), EnrollmentStatus.CANCELLED, CourseStatus.PUBLISHED);
        var progress = progressByEnrollment(rows);
        return rows.stream().map(row -> summary(row, progress.get(row.getId()))).toList();
    }

    public CourseView course(Long courseId, Principal principal) {
        var enrollment = membership(student(principal), courseId);
        var course = enrollment.getCourse();
        requirePublished(enrollment);
        var timestamps = completions.findByEnrollmentId(enrollment.getId()).stream()
                .collect(Collectors.toMap(p -> p.getLesson().getId(), LessonProgressEntity::getCompletedAt));
        var content = lessons.findByCourseIdOrderByPositionAsc(courseId);
        var byModule = content.stream()
                .collect(Collectors.groupingBy(l -> l.getModule().getId(),
                        Collectors.mapping(l -> new LessonView(l.getId(), l.getTitle(), l.getDescription(),
                                l.getVideoId(), l.getPosition(), timestamps.containsKey(l.getId()),
                                timestamps.get(l.getId())), Collectors.toList())));
        var curriculum = modules.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(m -> new ModuleView(m.getId(), m.getTitle(), m.getPosition(),
                        byModule.getOrDefault(m.getId(), List.of()))).toList();
        var next = curriculum.stream().flatMap(m -> m.lessons().stream())
                .filter(l -> !l.completed()).map(LessonView::id).findFirst().orElse(null);
        var progress = Progress.of(timestamps.size(), content.size());
        return new CourseView(summary(enrollment, progress), course.getDescription(), curriculum, next);
    }

    public List<Student> roster(Long courseId, Principal principal) {
        var actor = account(principal);
        var course = courses.findById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
        if (actor.getRole() != Role.ADMIN && (actor.getRole() != Role.INSTRUCTOR
                || !actor.getId().equals(course.getInstructor().getId()))) {
            throw new AccessDeniedException("Course owner required");
        }
        var rows = enrollments.findByCourseIdAndStatusNotOrderByIdAsc(courseId, EnrollmentStatus.CANCELLED);
        var progress = progressByEnrollment(rows);
        return rows.stream().map(e -> new Student(e.getStudent().getId(), e.getStudent().getUsername(),
                e.getStatus(), e.getEnrolledAt(), progress.get(e.getId()))).toList();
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
        if (!user.canAccessLearning()) throw new AccessDeniedException("Student required");
        return user;
    }

    public Enrollment progress(Long courseId, Principal principal) {
        var row = membership(student(principal), courseId);
        requirePublished(row);
        return summary(row, progressFor(row));
    }

    // Serialize only this student's writes, including cancellation and retries.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Enrollment completeLesson(Long courseId, Long lessonId, Principal principal) {
        var row = lockedMembership(student(principal), courseId);
        requirePublished(row);
        var lesson = lessons.findByIdAndCourseId(lessonId, courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lesson not found"));
        var time = now();
        if (!completions.existsByEnrollmentIdAndLessonId(row.getId(), lessonId)) {
            if (row.getStatus() != EnrollmentStatus.ACTIVE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Enrollment already completed");
            }
            completions.saveAndFlush(new LessonProgressEntity(row, lesson, time));
        }
        var progress = progressFor(row);
        finishIfComplete(row, progress, time);
        return summary(row, progress);
    }

    private void requirePublished(EnrollmentEntity row) {
        if (row.getCourse().getStatus() != CourseStatus.PUBLISHED) {
            throw new CourseNotFoundException(row.getCourse().getId());
        }
    }

    private EnrollmentEntity lockedMembership(UserEntity student, Long courseId) {
        return enrollments.findForUpdateByStudentIdAndCourseId(student.getId(), courseId)
                .filter(e -> e.getStatus() != EnrollmentStatus.CANCELLED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));
    }

    private LocalDateTime now() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    private void finishIfComplete(EnrollmentEntity row, Progress progress, LocalDateTime time) {
        if (row.getStatus() == EnrollmentStatus.ACTIVE && progress.totalLessons() > 0
                && progress.completedLessons() == progress.totalLessons()) {
            row.complete(time);
        }
    }

    private Map<Long, Progress> progressByEnrollment(List<EnrollmentEntity> rows) {
        if (rows.isEmpty()) return Map.of();
        return completions.counts(rows.stream().map(EnrollmentEntity::getId).toList()).stream()
                .collect(Collectors.toMap(LessonProgressRepository.Counts::getEnrollmentId,
                        c -> Progress.of(c.getDone(), c.getTotal())));
    }

    private Progress progressFor(EnrollmentEntity row) {
        return progressByEnrollment(List.of(row)).get(row.getId());
    }

    private Enrollment summary(EnrollmentEntity enrollment, Progress progress) {
        var course = enrollment.getCourse();
        return new Enrollment(enrollment.getId(), course.getId(), course.getTitle(),
                course.getInstructor().getUsername(), enrollment.getStatus(),
                enrollment.getEnrolledAt(), enrollment.getCompletedAt(), progress);
    }
}
