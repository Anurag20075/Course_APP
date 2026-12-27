package com.course_app.Course_App.Service;

import com.course_app.Course_App.DTO.Curriculum.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.*;
import com.course_app.Course_App.exception.CourseNotFoundException;
import com.course_app.Course_App.exception.InvalidCourseRequestException;
import com.course_app.Course_App.utils.VideoId;
import java.security.Principal;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class CurriculumService {
    private final CourseRepo courses;
    private final UserRepository users;
    private final ModuleRepository modules;
    private final LessonRepository lessons;

    private CourseEntity authorize(Long id, Principal principal, boolean writing) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        var result = writing ? courses.findForUpdateById(id) : courses.findById(id);
        var course = result.orElseThrow(() -> new CourseNotFoundException(id));
        var actor = users.findByEmail(principal.getName())
                .orElseThrow(() -> new AccessDeniedException("Unknown account"));
        if (actor.getRole() != Role.ADMIN && (actor.getRole() != Role.INSTRUCTOR
                || !actor.getId().equals(course.getInstructor().getId()))) {
            throw new AccessDeniedException("Course owner required");
        }
        if (writing && course.getStatus() != CourseStatus.DRAFT) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Switch the course to draft before editing");
        }
        return course;
    }

    private ModuleEntity module(Long courseId, Long moduleId) {
        return modules.findByIdAndCourseId(moduleId, courseId).orElseThrow(CurriculumService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Curriculum item not found");
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> modules(Long courseId, Principal actor) {
        authorize(courseId, actor, false);
        return modules.findByCourseIdOrderByPositionAsc(courseId).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<LessonResponse> lessons(Long courseId, Long moduleId, Principal actor) {
        authorize(courseId, actor, false);
        module(courseId, moduleId);
        return lessons.findByModuleIdOrderByPositionAsc(moduleId).stream().map(this::view).toList();
    }

    public ModuleResponse saveModule(Long courseId, Long id, ModuleRequest request, Principal actor) {
        var course = authorize(courseId, actor, true);
        var siblings = modules.findByCourseIdOrderByPositionAsc(courseId);
        var item = select(siblings, id, ModuleEntity::getId, ModuleEntity::new);
        item.setCourse(course);
        item.setTitle(request.title());
        place(siblings, item, request.position(), ModuleEntity::setPosition, modules);
        return view(modules.save(item));
    }

    public LessonResponse saveLesson(Long courseId, Long moduleId, Long id, LessonRequest request, Principal actor) {
        authorize(courseId, actor, true);
        var parent = module(courseId, moduleId);
        var siblings = lessons.findByModuleIdOrderByPositionAsc(moduleId);
        var item = select(siblings, id, LessonEntity::getId, LessonEntity::new);
        item.setVideoId(VideoId.parse(request.videoUrl()));
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setModule(parent);
        item.setCourseId(courseId);
        place(siblings, item, request.position(), LessonEntity::setPosition, lessons);
        return view(lessons.save(item));
    }

    public void deleteModule(Long courseId, Long id, Principal actor) {
        authorize(courseId, actor, true);
        var siblings = modules.findByCourseIdOrderByPositionAsc(courseId);
        var item = select(siblings, id, ModuleEntity::getId, ModuleEntity::new);
        if (lessons.existsByModuleId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Remove lessons first");
        }
        remove(siblings, item, ModuleEntity::setPosition, modules);
    }

    public void deleteLesson(Long courseId, Long moduleId, Long id, Principal actor) {
        authorize(courseId, actor, true);
        module(courseId, moduleId);
        var siblings = lessons.findByModuleIdOrderByPositionAsc(moduleId);
        var item = select(siblings, id, LessonEntity::getId, LessonEntity::new);
        remove(siblings, item, LessonEntity::setPosition, lessons);
    }

    // Called only after the course service locks the course and authorizes the editor.
    public void preparePublication(CourseEntity course) {
        if (!modules.existsByCourseId(course.getId())) {
            var module = new ModuleEntity();
            module.setCourse(course);
            module.setTitle("Course Content");
            module.setPosition(1);
            var lesson = new LessonEntity();
            lesson.setModule(modules.save(module));
            lesson.setCourseId(course.getId());
            lesson.setTitle(course.getTitle());
            lesson.setVideoId(course.getVideoUrl());
            lesson.setPosition(1);
            lessons.save(lesson);
        } else if (modules.countEmpty(course.getId()) > 0) {
            throw new InvalidCourseRequestException();
        }
    }

    private static <T> T select(List<T> siblings, Long id, Function<T, Long> key, Supplier<T> create) {
        if (id == null) return create.get();
        return siblings.stream().filter(row -> id.equals(key.apply(row))).findFirst()
                .orElseThrow(CurriculumService::missing);
    }

    // MySQL checks uniqueness immediately. Park only affected siblings above the
    // current dense range before assigning their final one-based positions.
    private static <T> void place(List<T> rows, T item, Integer requested, BiConsumer<T, Integer> set,
                                  JpaRepository<T, Long> repo) {
        int from = rows.indexOf(item);
        int size = rows.size();
        int end = from < 0 ? size + 1 : size;
        int to = requested == null ? (from < 0 ? end : from + 1) : requested;
        if (to < 1 || to > end) throw new InvalidCourseRequestException();
        if (from == to - 1 || (from < 0 && to == end)) {
            set.accept(item, to);
            return;
        }
        int first = Math.min(from < 0 ? size : from, to - 1);
        int last = from < 0 ? size - 1 : Math.max(from, to - 1);
        for (int i = first; i <= last; i++) set.accept(rows.get(i), end + i + 1);
        repo.flush();
        var ordered = new java.util.ArrayList<>(rows);
        if (from >= 0) ordered.remove(from);
        ordered.add(to - 1, item);
        for (int i = first; i <= (from < 0 ? size : last); i++) set.accept(ordered.get(i), i + 1);
    }

    private static <T> void remove(List<T> rows, T item, BiConsumer<T, Integer> set, JpaRepository<T, Long> repo) {
        int index = rows.indexOf(item);
        repo.delete(item);
        for (int i = index + 1; i < rows.size(); i++) set.accept(rows.get(i), rows.size() + i + 1);
        repo.flush();
        for (int i = index + 1; i < rows.size(); i++) set.accept(rows.get(i), i);
    }

    private ModuleResponse view(ModuleEntity m) {
        return new ModuleResponse(m.getId(), m.getTitle(), m.getPosition());
    }

    private LessonResponse view(LessonEntity l) {
        return new LessonResponse(l.getId(), l.getTitle(), l.getDescription(), l.getVideoId(), l.getPosition());
    }
}
