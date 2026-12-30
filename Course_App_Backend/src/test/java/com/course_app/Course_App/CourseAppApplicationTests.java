package com.course_app.Course_App;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Optional;
import com.course_app.Course_App.catalog.CatalogDto.*;
import com.course_app.Course_App.certificate.Certificate;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;
import com.course_app.Course_App.Entity.CourseEntity;
import com.course_app.Course_App.Entity.CourseStatus;
import com.course_app.Course_App.utils.JwtUtils;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.Entity.EnrollmentEntity;
import com.course_app.Course_App.Entity.LessonEntity;
import com.course_app.Course_App.Repo.LessonProgressRepository;
import org.springframework.test.util.ReflectionTestUtils;
import com.course_app.Course_App.Entity.EnrollmentStatus;
import com.course_app.Course_App.Repo.EnrollmentRepository;
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Repo.UserRepository;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
        "spring.flyway.enabled=false"
})
@AutoConfigureMockMvc
class CourseAppApplicationTests {
    private static final String TEST_KEY = UUID.randomUUID().toString();

    @org.springframework.test.context.DynamicPropertySource
    static void settings(org.springframework.test.context.DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> TEST_KEY);
    }

    @Autowired MockMvc mvc;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper mapper;
    @MockitoBean com.course_app.Course_App.quiz.QuizRepository quizzes;
    @MockitoBean com.course_app.Course_App.quiz.QuizAttemptRepository quizAttempts;
    @MockitoBean com.course_app.Course_App.certificate.CertificateRepository certificates;
    @MockitoBean com.course_app.Course_App.account.ApplicationRepository applications;
    @MockitoBean com.course_app.Course_App.account.StatusEventRepository events;
    @MockitoBean UserRepository users;
    @MockitoBean CourseRepo courses;
    @MockitoBean EnrollmentRepository enrollments;
    @MockitoBean LessonProgressRepository completions;
    @MockitoBean com.course_app.Course_App.Repo.ModuleRepository modules;
    @MockitoBean com.course_app.Course_App.Repo.LessonRepository lessons;

    private static final String LOGIN = """
            {"email":"learner@example.org","password":"sample-pass"}
            """;

    @Test
    void contextLoads() {
    }

    @Test
    void registersStudentWithHashedPassword() throws Exception {
        mvc.perform(post("/auth/register").contentType("application/json").content("""
                {"email":"learner@example.org","username":"learner","password":"sample-pass"}
                """)).andExpect(status().isCreated());
        verify(users).save(argThat(user -> user.getRole() == Role.STUDENT
                && encoder.matches("sample-pass", user.getPassword())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", " instructor ", "AdMiN", "ROLE_ADMIN"})
    void rejectsPrivilegeRequests(String role) throws Exception {
        mvc.perform(post("/auth/register").contentType("application/json").content("""
                {"email":"learner@example.org","username":"learner","password":"sample-pass","role":"%s"}
                """.formatted(role))).andExpect(status().isBadRequest());
        verifyNoInteractions(users);
    }

    private void existingStudent() {
        UserEntity user = new UserEntity();
        user.setEmail("learner@example.org");
        user.setRole(Role.STUDENT);
        user.setPassword(encoder.encode("sample-pass"));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    @Test
    void loginTokenAuthenticatesButCannotGrantAdminAccess() throws Exception {
        existingStudent();
        String body = mvc.perform(post("/auth/login").contentType("application/json").content(LOGIN))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andReturn().getResponse().getContentAsString();
        String token = mapper.readTree(body).path("data").path("token").asString();
        mvc.perform(delete("/courses/delete/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(courses);
    }

    @Test
    void wrongPasswordReturnsUnauthorized() throws Exception {
        existingStudent();
        mvc.perform(post("/auth/login").contentType("application/json").content(LOGIN.replace("sample-pass", "wrong")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void validatesRequestsBeforeAuthentication() throws Exception {
        mvc.perform(post("/auth/login").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType("application/json").content("""
                {"email":"bad","username":" ","password":"short"}
                """)).andExpect(status().isBadRequest());
        verifyNoInteractions(users);
    }

    @Test
    void rejectsAmbiguousAuthorizationBeforeCatalogAccess() throws Exception {
        mvc.perform(get("/courses").header("Authorization", "Basic ignored", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/courses").header("Authorization", "Basic ignored, Bearer invalid"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(users, courses);
    }

    @Test
    void rejectsOversizedUtf8PasswordBeforeLookup() throws Exception {
        mvc.perform(post("/auth/login").contentType("application/json")
                .content(LOGIN.replace("sample-pass", "é".repeat(37))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(users);
    }

    @Test
    void reportsClientErrorsWithoutRepositoryCalls() throws Exception {
        mvc.perform(get("/courses/search")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(post("/auth/login").contentType("text/plain").content(LOGIN))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(users, courses);
    }

    @Test
    void loginOutageDoesNotExposeDatabaseDetails() throws Exception {
        when(users.findByEmail(anyString())).thenThrow(
                new org.springframework.dao.DataAccessResourceFailureException("private database details"));
        mvc.perform(post("/auth/login").contentType("application/json").content(LOGIN))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Service temporarily unavailable"));
    }

    @Test
    void onlyCatalogIsPublic() throws Exception {
        mvc.perform(get("/courses")).andExpect(status().isOk());
        mvc.perform(get("/courses/enroll/1")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/courses/delete/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/courses").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void rejectsExpiredSignedTokenBeforeUserLookup() throws Exception {
        var jwt = new com.course_app.Course_App.utils.JwtUtils(TEST_KEY, -60000L);
        var principal = org.springframework.security.core.userdetails.User.withUsername("learner@example.org")
                .password("unused").roles("STUDENT").build();
        mvc.perform(get("/courses").header("Authorization", "Bearer " + jwt.generateToken(principal)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired token"));
        verifyNoInteractions(users);
    }

    @Test
    void acceptsLegacyStudentRoleField() throws Exception {
        mvc.perform(post("/auth/register").contentType("application/json").content("""
                {"email":"learner@example.org","username":"learner","password":"sample-pass","role":"STUDENT"}
                """)).andExpect(status().isCreated());
        verify(users).save(argThat(user -> user.getRole() == Role.STUDENT));
    }

    @Autowired JwtUtils jwt;

    private static final PageRequest FIRST = PageRequest.of(0, 20, Sort.by("id").descending());
    private static final ManagedCourse DRAFT = new ManagedCourse(7L, "Java", "Basics", "abcdefghijk",
            CourseStatus.DRAFT, 1L, "user1", 0, 2, 3);

    @Test
    void instructorListUsesAuthenticatedOwnerEvenWithSpoofedFilter() throws Exception {
        when(courses.managedCourses(1L, CourseStatus.DRAFT, "Java", FIRST))
                .thenReturn(new PageImpl<>(List.of(DRAFT), FIRST, 1));
        mvc.perform(get("/instructor/courses").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .param("instructorId", "99").param("status", "DRAFT").param("q", " Java "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].instructorId").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void draftDetailsAreScopedToOwnerUnlessAdmin() throws Exception {
        when(courses.managedCourse(7L, 1L)).thenReturn(Optional.of(DRAFT));
        when(courses.managedCourse(7L, null)).thenReturn(Optional.of(DRAFT));
        mvc.perform(get("/instructor/courses/7").header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        mvc.perform(get("/instructor/courses/7").header("Authorization", bearer(account(2, Role.INSTRUCTOR))))
                .andExpect(status().isNotFound());
        verify(courses).managedCourse(7L, 2L);
        mvc.perform(get("/instructor/courses/7").header("Authorization", bearer(account(3, Role.ADMIN))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.videoUrl").value("abcdefghijk"));
    }

    @Test
    void instructorCountsAreScoped() throws Exception {
        when(courses.instructorDashboard(1L)).thenReturn(new Dashboard(2, 1, 1, 5, 3, 2, 8, 4, 1));
        mvc.perform(get("/instructor/dashboard").header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.uniqueStudents").value(5))
                .andExpect(jsonPath("$.totalCertificatesIssued").value(1));
    }

    @Test
    void administratorCanFilterAllCourses() throws Exception {
        var page = PageRequest.of(1, 1, Sort.by("id").descending());
        when(courses.managedCourses(1L, null, "", page)).thenReturn(new PageImpl<>(List.of(DRAFT), page, 2));
        mvc.perform(get("/admin/courses?instructorId=1&page=1&size=1")
                .header("Authorization", bearer(account(3, Role.ADMIN))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.items[0].lessonCount").value(3));
    }

    @Test
    void administratorCanFilterRevokedCertificates() throws Exception {
        var cert = mock(Certificate.class);
        when(cert.getRecipient()).thenReturn("Original name");
        when(cert.getRevokedAt()).thenReturn(java.time.LocalDateTime.now());
        when(certificates.search(7L, true, "name", FIRST)).thenReturn(new PageImpl<>(List.of(cert), FIRST, 1));
        mvc.perform(get("/admin/certificates?courseId=7&status=REVOKED&q=name")
                .header("Authorization", bearer(account(3, Role.ADMIN))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].studentName").value("Original name"))
                .andExpect(jsonPath("$.items[0].status").value("REVOKED"))
                .andExpect(jsonPath("$.items[0].enrollment").doesNotExist());
    }

    @Test
    void publicPreviewGroupsLessonsAndKeepsEmptyModulesWithoutPrivateContent() throws Exception {
        when(courses.publishedOutline(7L)).thenReturn(List.of(
                new CourseRepo.OutlineRow(1L, "Basics", 1, 3L, "One", 1),
                new CourseRepo.OutlineRow(1L, "Basics", 1, 4L, "Two", 2),
                new CourseRepo.OutlineRow(2L, "Next", 2, null, null, null)));
        mvc.perform(get("/courses/7/curriculum")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLessons").value(2)).andExpect(jsonPath("$.totalModules").value(2))
                .andExpect(jsonPath("$.modules[0].lessons[1].title").value("Two"))
                .andExpect(jsonPath("$.modules[1].lessons").isEmpty())
                .andExpect(jsonPath("$..videoId").doesNotExist()).andExpect(jsonPath("$..description").doesNotExist());
        mvc.perform(get("/courses/8/curriculum")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/courses", "/admin/certificates", "/instructor/dashboard",
            "/instructor/courses", "/instructor/courses/7"})
    void managementReadsRejectAnonymousAndStudent(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header("Authorization", bearer(account(2, Role.STUDENT))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(courses, certificates);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin/courses?size=101", "/admin/courses?instructorId=0",
            "/admin/certificates?page=-1", "/admin/certificates?status=INVALID"})
    void adminFiltersAreValidatedAndInstructorCannotUseThem(String path) throws Exception {
        mvc.perform(get(path).header("Authorization", bearer(account(2, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(get(path).header("Authorization", bearer(account(3, Role.ADMIN))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(courses, certificates);
    }

    private static final String COURSE = """
            {"title":"Java","description":"Basics","videoUrl":"https://youtu.be/abcdefghijk",
             "instructor":"Someone else","instructorId":99,"status":"PUBLISHED"}
            """;

    @Test
    void passwordChangeRevokesPreviousTokenAndRequiresCurrentPassword() throws Exception {
        var learner = account(7, Role.STUDENT);
        learner.setPassword(encoder.encode("sample-pass"));
        var token = bearer(learner);
        when(users.findForUpdateByEmail(learner.getEmail())).thenReturn(Optional.of(learner));
        var body = """
                {"currentPassword":"sample-pass","newPassword":"updated-pass"}
                """;
        mvc.perform(put("/me/password").contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/me/password").header("Authorization", token).contentType("application/json")
                .content(body.replace("sample-pass", "incorrect")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/me/password").header("Authorization", token).contentType("application/json")
                .content(body.replace("updated-pass", "sample-pass")))
                .andExpect(status().isConflict());
        for (String invalid : List.of("short", "界".repeat(25))) {
            mvc.perform(put("/me/password").header("Authorization", token).contentType("application/json")
                    .content(body.replace("updated-pass", invalid)))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(put("/me/password").header("Authorization", token).contentType("application/json")
                .content(body)).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertTrue(encoder.matches("updated-pass", learner.getPassword()));
        mvc.perform(get("/me").header("Authorization", token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/login").contentType("application/json")
                .content("""
                        {"email":"user7@example.org","password":"updated-pass"}
                        """)).andExpect(status().isOk());
    }

    private UserEntity account(long id, Role role) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername("user" + id);
        user.setEmail("user" + id + "@example.org");
        user.setRole(role);
        user.setPassword("unused");
        return user;
    }

    private String bearer(UserEntity actor) {
        when(users.findByEmail(actor.getEmail())).thenReturn(Optional.of(actor));
        var principal = org.springframework.security.core.userdetails.User.withUsername(actor.getEmail())
                .password("unused").roles(actor.getRole().name()).build();
        return "Bearer " + jwt.generateToken(principal);
    }

    private CourseEntity course() {
        CourseEntity course = new CourseEntity();
        course.setId(7L);
        course.setInstructor(account(1L, Role.INSTRUCTOR));
        course.setTitle("Original");
        course.setVideoUrl("abcdefghijk");
        return course;
    }

    @Test
    void instructorCannotSpoofOwnerOrPublishOnCreation() throws Exception {
        when(courses.save(any(CourseEntity.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post("/courses/add").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content(COURSE))
                .andExpect(status().isOk()).andExpect(jsonPath("$.instructor").value("user1"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.videoUrl").value("abcdefghijk"));
        verify(courses).save(argThat(c -> c.getInstructor().getId().equals(1L)));
    }

    @Test
    void anotherInstructorCannotEdit() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(account(2, Role.INSTRUCTOR)))
                .contentType("application/json").content(COURSE)).andExpect(status().isForbidden());
        verify(courses, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"INSTRUCTOR", "ADMIN"})
    void ownerOrAdminCanPublishWithoutTransferringOwnership(String role) throws Exception {
        UserEntity actor = account(role.equals("ADMIN") ? 2 : 1, Role.valueOf(role));
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        when(courses.save(any(CourseEntity.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(actor))
                .contentType("application/json").content(COURSE))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.instructor").value("user1"));
    }

    @Test
    void adminCannotAssignStudentAsInstructor() throws Exception {
        when(users.findById(99L)).thenReturn(Optional.of(account(99, Role.STUDENT)));
        mvc.perform(post("/courses/add").header("Authorization", bearer(account(2, Role.ADMIN)))
                .contentType("application/json").content(COURSE)).andExpect(status().isBadRequest());
        verifyNoInteractions(courses);
    }

    @Test
    void publicReadsUsePublishedQueriesAndSafeDtos() throws Exception {
        CourseEntity published = course();
        published.setStatus(CourseStatus.PUBLISHED);
        when(courses.findByStatus(CourseStatus.PUBLISHED)).thenReturn(List.of(published));
        mvc.perform(get("/courses")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].instructor").value("user1"))
                .andExpect(jsonPath("$[0].legacyInstructor").doesNotExist());
        mvc.perform(get("/courses/8")).andExpect(status().isNotFound());
        verify(courses).findByIdAndStatus(8L, CourseStatus.PUBLISHED);
        mvc.perform(get("/courses/search").param("query", "Java")).andExpect(status().isOk());
        verify(courses).search(CourseStatus.PUBLISHED, "Java");
    }

    @Test
    void draftCanBeCreatedWithoutVideo() throws Exception {
        when(courses.save(any(CourseEntity.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post("/courses/add").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content("""
                    {"title":"Java","description":"Basics"}
                    """)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        verify(courses).save(argThat(course -> course.getVideoUrl() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "invalid"})
    void cannotPublishWithoutValidVideo(String video) throws Exception {
        CourseEntity draft = course();
        draft.setVideoUrl(null);
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(draft));
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content("""
                    {"title":"Java","description":"Basics","status":"PUBLISHED","videoUrl":"%s"}
                    """.formatted(video))).andExpect(status().isBadRequest());
        verify(courses, never()).save(any());
    }

    @Test
    void publishReusesExistingVideo() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        when(courses.save(any(CourseEntity.class))).thenAnswer(call -> call.getArgument(0));
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content("""
                    {"title":"Java","description":"Basics","status":"PUBLISHED"}
                    """)).andExpect(status().isOk()).andExpect(jsonPath("$.videoUrl").value("abcdefghijk"));
    }

    @Test
    void insertingModuleShiftsExistingPositions() throws Exception {
        var first = new com.course_app.Course_App.Entity.ModuleEntity();
        first.setPosition(1);
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        when(modules.findByCourseIdOrderByPositionAsc(7L)).thenReturn(List.of(first));
        when(modules.save(any())).thenAnswer(call -> call.getArgument(0));
        mvc.perform(post("/courses/7/modules").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content("""
                    {"title":"Introduction","position":1}
                    """)).andExpect(status().isCreated()).andExpect(jsonPath("$.position").value(1));
        org.junit.jupiter.api.Assertions.assertEquals(2, first.getPosition());
        verify(modules).flush();
    }

    @Test
    void otherInstructorCannotReadLessons() throws Exception {
        when(courses.findById(7L)).thenReturn(Optional.of(course()));
        mvc.perform(get("/courses/7/modules/5/lessons").header("Authorization", bearer(account(2, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(modules, lessons);
    }

    @Test
    void lessonMustUseModuleInSameCourse() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        mvc.perform(post("/courses/7/modules/99/lessons").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content(COURSE)).andExpect(status().isNotFound());
        verifyNoInteractions(lessons);
    }

    @Test
    void cannotPublishEmptyModule() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        when(modules.existsByCourseId(7L)).thenReturn(true);
        when(modules.countEmpty(7L)).thenReturn(1L);
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content(COURSE)).andExpect(status().isBadRequest());
        verify(courses, never()).save(any());
    }

    @Test
    void publishedCurriculumRejectsWrites() throws Exception {
        var published = course();
        published.setStatus(CourseStatus.PUBLISHED);
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(published));
        mvc.perform(delete("/courses/7/modules/5").header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isConflict());
        verifyNoInteractions(modules);
    }

    @Test
    void noPublicOrStudentCurriculumAccess() throws Exception {
        mvc.perform(get("/courses/7/modules")).andExpect(status().isUnauthorized());
        mvc.perform(get("/courses/7/modules").header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isForbidden());
    }

    private CourseEntity published() {
        var course = course();
        course.setStatus(CourseStatus.PUBLISHED);
        return course;
    }

    @Test
    void authenticatedStudentOwnsEnrollment() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(published()));
        when(enrollments.saveAndFlush(any())).thenAnswer(call -> {
            EnrollmentEntity row = call.getArgument(0);
            ReflectionTestUtils.setField(row, "id", 11L);
            return row;
        });
        counts(0, 2);
        mvc.perform(post("/courses/7/enroll?studentId=42").header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(enrollments).saveAndFlush(argThat(e -> e.getStudent().getId().equals(3L)));
    }

    @Test
    void enrollmentEndpointsRequireStudent() throws Exception {
        mvc.perform(get("/my-learning")).andExpect(status().isUnauthorized());
        mvc.perform(post("/courses/7/enroll").header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/courses/7/enroll").header("Authorization", bearer(account(2, Role.ADMIN))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(enrollments);
    }

    @Test
    void cannotEnrollInDraft() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course()));
        mvc.perform(post("/courses/7/enroll").header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isNotFound());
        verifyNoInteractions(enrollments);
    }

    @Test
    void duplicateCancelAndRejoinReuseMembership() throws Exception {
        var student = account(3, Role.STUDENT);
        var course = published();
        var row = new EnrollmentEntity(student, course);
        ReflectionTestUtils.setField(row, "id", 11L);
        when(enrollments.findForUpdateByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(row));
        counts(1, 2);
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(course));
        when(enrollments.findByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(row));
        var token = bearer(student);
        mvc.perform(post("/courses/7/enroll").header("Authorization", token)).andExpect(status().isConflict());
        mvc.perform(delete("/courses/7/enroll").header("Authorization", token)).andExpect(status().isNoContent());
        mvc.perform(get("/my-learning/7").header("Authorization", token)).andExpect(status().isNotFound());
        mvc.perform(post("/courses/7/enroll").header("Authorization", token))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(enrollments, never()).saveAndFlush(any());
    }

    @Test
    void anotherStudentsCourseIsHidden() throws Exception {
        mvc.perform(get("/my-learning/7?studentId=3").header("Authorization", bearer(account(4, Role.STUDENT))))
                .andExpect(status().isNotFound());
        verify(enrollments).findByStudentIdAndCourseId(4L, 7L);
        verifyNoInteractions(modules, lessons);
    }

    @Test
    void unrelatedInstructorCannotListStudents() throws Exception {
        when(courses.findById(7L)).thenReturn(Optional.of(published()));
        mvc.perform(get("/instructor/courses/7/students").header("Authorization", bearer(account(2, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(enrollments);
    }

    @Test
    void activeEnrollmentPreventsUnpublishing() throws Exception {
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(published()));
        when(enrollments.existsByCourseIdAndStatusNot(7L, EnrollmentStatus.CANCELLED)).thenReturn(true);
        mvc.perform(put("/courses/update/7").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content(COURSE.replace("PUBLISHED", "DRAFT")))
                .andExpect(status().isConflict());
        verify(courses, never()).save(any());
    }

    private void counts(long done, long total) {
        var counts = mock(LessonProgressRepository.Counts.class);
        when(counts.getEnrollmentId()).thenReturn(11L);
        when(counts.getDone()).thenReturn(done);
        when(counts.getTotal()).thenReturn(total);
        when(completions.counts(List.of(11L))).thenReturn(List.of(counts));
    }

    private EnrollmentEntity learningRow() {
        var row = new EnrollmentEntity(account(3, Role.STUDENT), published());
        when(courses.findForUpdateById(7L)).thenReturn(Optional.of(row.getCourse()));
        ReflectionTestUtils.setField(row, "id", 11L);
        when(enrollments.findForUpdateByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(row));
        when(enrollments.findByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(row));
        return row;
    }

    private static final String COMPLETE = "/my-learning/7/lessons/12/complete";

    @Test
    void finalLessonCompletesOnceAndKeepsTimestamp() throws Exception {
        var row = learningRow();
        when(lessons.findByIdAndCourseId(12L, 7L)).thenReturn(Optional.of(new LessonEntity()));
        when(completions.existsByEnrollmentIdAndLessonId(11L, 12L)).thenReturn(false, true);
        counts(2, 2);
        var token = bearer(row.getStudent());
        mvc.perform(put(COMPLETE).header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.progress.percentage").value(100));
        var timestamp = row.getCompletedAt();
        mvc.perform(put(COMPLETE).header("Authorization", token)).andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals(timestamp, row.getCompletedAt());
        verify(completions, times(1)).saveAndFlush(any());
        mvc.perform(delete("/courses/7/enroll").header("Authorization", token)).andExpect(status().isConflict());
    }

    @Test
    void rejectsForeignLesson() throws Exception {
        var row = learningRow();
        mvc.perform(put(COMPLETE).header("Authorization", bearer(row.getStudent())))
                .andExpect(status().isNotFound());
        verify(lessons).findByIdAndCourseId(12L, 7L);
        verifyNoInteractions(completions);
    }

    @Test
    void cancelledMembershipCannotReadOrWriteProgress() throws Exception {
        var row = learningRow();
        row.cancel();
        var token = bearer(row.getStudent());
        mvc.perform(put(COMPLETE).header("Authorization", token)).andExpect(status().isNotFound());
        mvc.perform(get("/my-learning/7/progress").header("Authorization", token)).andExpect(status().isNotFound());
        verifyNoInteractions(completions);
    }

    @Test
    void onlyEnrolledStudentCanRecordCompletion() throws Exception {
        mvc.perform(put(COMPLETE)).andExpect(status().isUnauthorized());
        mvc.perform(put(COMPLETE).header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(put(COMPLETE + "?studentId=3").header("Authorization", bearer(account(4, Role.STUDENT))))
                .andExpect(status().isNotFound());
        verifyNoInteractions(completions);
    }

    @Test
    void partialProgressRemainsActive() throws Exception {
        var row = learningRow();
        when(lessons.findByIdAndCourseId(12L, 7L)).thenReturn(Optional.of(new LessonEntity()));
        counts(1, 3);
        mvc.perform(put(COMPLETE).header("Authorization", bearer(row.getStudent())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.progress.percentage").value(33));
    }

    @Test
    void noLessonsMeansZeroProgress() throws Exception {
        var row = learningRow();
        counts(0, 0);
        mvc.perform(get("/my-learning/7/progress").header("Authorization", bearer(row.getStudent())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.progress.percentage").value(0));
    }

    @Test
    void quizEndpointsEnforceRolesAndEnrollment() throws Exception {
        String manage = "/instructor/courses/7/quizzes";
        String learn = "/my-learning/7/quizzes";
        mvc.perform(get(learn)).andExpect(status().isUnauthorized());
        mvc.perform(get(manage).header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isForbidden());
        mvc.perform(get(learn).header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(get(learn).header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isNotFound());
        when(courses.findById(7L)).thenReturn(Optional.of(published()));
        mvc.perform(get(manage + "/1/results").header("Authorization", bearer(account(2, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(quizzes, quizAttempts);
    }

    @Test
    void validatesNestedQuizFields() throws Exception {
        mvc.perform(post("/instructor/courses/7/quizzes").header("Authorization", bearer(account(1, Role.INSTRUCTOR)))
                .contentType("application/json").content("""
                    {"title":"Java","passPercentage":70,"maxAttempts":2,
                     "questions":[{"prompt":"Example","options":["one"],"correctIndex":0}]}
                    """)).andExpect(status().isBadRequest());
        verifyNoInteractions(quizzes);
    }

    @Test
    void cancelledStudentCannotAttemptQuiz() throws Exception {
        var row = learningRow();
        row.cancel();
        mvc.perform(post("/my-learning/7/quizzes/1/attempts").header("Authorization", bearer(row.getStudent()))
                .contentType("application/json").content("""
                    {"attemptNumber":1,"answers":[{"questionId":1,"optionIndex":0}]}
                    """)).andExpect(status().isNotFound());
        verifyNoInteractions(quizzes, quizAttempts);
    }

    @Test
    void certificateAccessRequiresRoleAndOwnership() throws Exception {
        var url = "/my-learning/7/certificate";
        mvc.perform(put(url)).andExpect(status().isUnauthorized());
        mvc.perform(put(url).header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(get(url + "/pdf").header("Authorization", bearer(account(4, Role.STUDENT))))
                .andExpect(status().isNotFound());
        mvc.perform(put("/admin/certificates/" + UUID.randomUUID() + "/revoke")
                .header("Authorization", bearer(account(4, Role.STUDENT)))).andExpect(status().isForbidden());
        verifyNoInteractions(certificates);
    }

    @Test
    void incompleteEnrollmentCannotClaimCertificate() throws Exception {
        var row = learningRow();
        mvc.perform(put("/my-learning/7/certificate").header("Authorization", bearer(row.getStudent())))
                .andExpect(status().isConflict());
        verifyNoInteractions(certificates);
    }

    @Test
    void publicVerificationDoesNotExposeEnrollmentOrEmail() throws Exception {
        var row = learningRow();
        row.complete(java.time.LocalDateTime.now());
        when(certificates.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        var result = mvc.perform(put("/my-learning/7/certificate").header("Authorization", bearer(row.getStudent())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALID"))
                .andReturn().getResponse().getContentAsString();
        var code = mapper.readTree(result).get("verificationCode").asString();
        var saved = org.mockito.ArgumentCaptor.forClass(com.course_app.Course_App.certificate.Certificate.class);
        verify(certificates).saveAndFlush(saved.capture());
        when(certificates.findByVerificationCode(code)).thenReturn(Optional.of(saved.getValue()));
        mvc.perform(get("/certificates/verify/" + code)).andExpect(status().isOk())
                .andExpect(jsonPath("$.recipient").value("user3"))
                .andExpect(jsonPath("$.enrollmentId").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.studentId").doesNotExist());
        mvc.perform(get("/certificates/verify/bad-code")).andExpect(status().isNotFound());
    }

    @Test
    void profileUpdateDoesNotAcceptPrivilegesOrCredentials() throws Exception {
        var actor = account(3, Role.STUDENT);
        when(users.findForUpdateByEmail(actor.getEmail())).thenReturn(Optional.of(actor));
        mvc.perform(put("/me").header("Authorization", bearer(actor)).contentType("application/json").content("""
                {"displayName":"Aarav","bio":"Java","role":"ADMIN","id":5,"email":"new@example.org"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.id").value(3)).andExpect(jsonPath("$.email").value(actor.getEmail()))
                .andExpect(jsonPath("$.displayName").value("Aarav")).andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void managementEndpointsRejectNonAdmins() throws Exception {
        mvc.perform(get("/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/dashboard").header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").header("Authorization", bearer(account(1, Role.INSTRUCTOR))))
                .andExpect(status().isForbidden());
        mvc.perform(put("/admin/instructor-applications/1/review")
                .header("Authorization", bearer(account(3, Role.STUDENT))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(applications);
    }

    @Test
    void suspensionRejectsLoginAndInvalidatesOldBearerPermanently() throws Exception {
        var student = account(3, Role.STUDENT);
        var old = bearer(student);
        student.changeSuspension(true);
        mvc.perform(get("/me").header("Authorization", old)).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/login").contentType("application/json")
                .content(LOGIN.replace("learner@example.org", student.getEmail())))
                .andExpect(status().isUnauthorized());
        student.changeSuspension(false);
        mvc.perform(get("/me").header("Authorization", old)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCannotSuspendAdmin() throws Exception {
        var admin = account(2, Role.ADMIN);
        when(users.findForUpdateById(2L)).thenReturn(Optional.of(admin));
        mvc.perform(put("/admin/users/2/status").header("Authorization", bearer(admin))
                .contentType("application/json").content("""
                {"suspended":true,"reason":"Testing"}
                """)).andExpect(status().isForbidden());
        verifyNoInteractions(events);
    }

    @Test
    void duplicateStatusWritesOnlyRecordOneEvent() throws Exception {
        var student = account(3, Role.STUDENT);
        var admin = bearer(account(2, Role.ADMIN));
        when(users.findForUpdateById(3L)).thenReturn(Optional.of(student));
        for (int i = 0; i < 2; i++) {
            mvc.perform(put("/admin/users/3/status").header("Authorization", admin)
                    .contentType("application/json").content("""
                    {"suspended":true,"reason":"Testing"}
                    """)).andExpect(status().isOk()).andExpect(jsonPath("$.suspended").value(true))
                    .andExpect(jsonPath("$.learningAccess").value(false));
        }
        verify(events).save(any());
    }

    @Test
    void pendingApplicationPreventsDuplicate() throws Exception {
        var user = account(3, Role.STUDENT);
        when(users.findForUpdateByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(applications.existsByApplicantIdAndStatus(3L,
                com.course_app.Course_App.account.InstructorApplication.Status.PENDING)).thenReturn(true);
        mvc.perform(post("/me/instructor-applications").header("Authorization", bearer(user))
                .contentType("application/json").content("""
                {"motivation":"Teaching Java"}
                """)).andExpect(status().isConflict());
        verify(applications, never()).saveAndFlush(any());
    }

    @Test
    void approvalRequiresNewTokenAndPreservesLearningAccess() throws Exception {
        var user = account(3, Role.STUDENT);
        var old = bearer(user);
        user.approveInstructor();
        mvc.perform(get("/me").header("Authorization", old)).andExpect(status().isUnauthorized());
        var token = "Bearer " + jwt.generateToken(new com.course_app.Course_App.account.AccountPrincipal(user));
        mvc.perform(get("/my-learning").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/me").header("Authorization", token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"));
    }

    @Test
    void validatesAdminPageAndRole() throws Exception {
        var admin = bearer(account(2, Role.ADMIN));
        mvc.perform(get("/admin/users?size=101").header("Authorization", admin)).andExpect(status().isBadRequest());
        mvc.perform(get("/admin/users?role=FAKE").header("Authorization", admin)).andExpect(status().isBadRequest());
    }
}
