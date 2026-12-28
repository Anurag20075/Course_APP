package com.course_app.Course_App.Service.ServiceImpl;

import java.security.Principal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.course_app.Course_App.Repo.EnrollmentRepository;
import java.util.List;
import com.course_app.Course_App.utils.VideoId;
import com.course_app.Course_App.Service.CurriculumService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.course_app.Course_App.DTO.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.Service.CourseService;
import com.course_app.Course_App.exception.CourseNotFoundException;
import com.course_app.Course_App.exception.DuplicateResourceException;
import com.course_app.Course_App.exception.InvalidCourseRequestException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseServiceImpl implements CourseService {
    private final CourseRepo courses;
    private final EnrollmentRepository enrollments;
    private final CurriculumService curriculum;
    private final UserRepository users;

    @Override
    public List<CourseResponse> getCourses() {
        return courses.findByStatus(CourseStatus.PUBLISHED).stream().map(this::response).toList();
    }

    @Override
    public CourseResponse getCourse(Long id) {
        return courses.findByIdAndStatus(id, CourseStatus.PUBLISHED).map(this::response)
                .orElseThrow(() -> new CourseNotFoundException(id));
    }

    @Override
    public List<CourseResponse> searchCourses(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getCourses();
        }
        return courses.search(CourseStatus.PUBLISHED, keyword.trim()).stream().map(this::response).toList();
    }

    @Override
    @Transactional
    public CourseResponse addCourse(CreateCourseRequest request, Principal principal) {
        UserEntity actor = currentUser(principal);
        UserEntity owner;
        if (actor.getRole() == Role.ADMIN) {
            if (request.instructorId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Instructor ID is required when an admin creates a course");
            }
            owner = users.findById(request.instructorId()).filter(u -> u.getRole() == Role.INSTRUCTOR && !u.isSuspended())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid instructor ID"));
        } else if (actor.getRole() == Role.INSTRUCTOR) {
            owner = actor;
        } else {
            throw new AccessDeniedException("Instructor required");
        }
        if (courses.existsByTitle(request.title())) {
            throw new DuplicateResourceException(request.title());
        }
        CourseEntity course = new CourseEntity();
        course.setInstructor(owner);
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setVideoUrl(VideoId.parse(request.videoUrl()));
        return response(courses.save(course));
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public CourseResponse updateCourse(Long id, UpdateCourseRequest request, Principal principal) {
        UserEntity actor = currentUser(principal);
        CourseEntity course = courses.findForUpdateById(id).orElseThrow(() -> new CourseNotFoundException(id));
        if (actor.getRole() != Role.ADMIN && (actor.getRole() != Role.INSTRUCTOR
                || !actor.getId().equals(course.getInstructor().getId()))) {
            throw new AccessDeniedException("Course owner required");
        }
        if (courses.existsByTitleAndIdNot(request.title(), id)) {
            throw new DuplicateResourceException(request.title());
        }
        CourseStatus status = request.status() == null ? course.getStatus() : request.status();
        if (status == CourseStatus.DRAFT && course.getStatus() == CourseStatus.PUBLISHED
                && enrollments.existsByCourseIdAndStatusNot(id, EnrollmentStatus.CANCELLED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Enrolled students still have access to this course");
        }
        String video = request.videoUrl() == null ? course.getVideoUrl() : VideoId.parse(request.videoUrl());
        if (status == CourseStatus.PUBLISHED && video == null) {
            throw new InvalidCourseRequestException();
        }
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setVideoUrl(video);
        course.setStatus(status);
        if (status == CourseStatus.PUBLISHED) {
            curriculum.preparePublication(course);
        }
        return response(courses.save(course));
    }

    @Override
    @Transactional
    public void deleteCourse(Long id, Principal principal) {
        if (currentUser(principal).getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Administrator required");
        }
        courses.delete(courses.findForUpdateById(id).orElseThrow(() -> new CourseNotFoundException(id)));
    }

    private UserEntity currentUser(Principal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Unknown account"));
    }

    private CourseResponse response(CourseEntity course) {
        return new CourseResponse(course.getId(), course.getTitle(), course.getDescription(),
                course.getInstructor().getUsername(), course.getVideoUrl(), course.getStatus());
    }
}
