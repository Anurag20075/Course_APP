package com.course_app.Course_App;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Optional;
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
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Repo.UserRepository;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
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
    @MockitoBean UserRepository users;
    @MockitoBean CourseRepo courses;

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
}
