package com.course_app.Course_App.account;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class AccountServiceTests {
    private final UserRepository users = mock(UserRepository.class);
    private final ApplicationRepository applications = mock(ApplicationRepository.class);
    private final AccountService service = new AccountService(users, applications, mock(StatusEventRepository.class),
            mock(org.springframework.security.crypto.password.PasswordEncoder.class));
    private final UserEntity student = new UserEntity();
    private final AccountDto.Review approval = new AccountDto.Review(AccountDto.Decision.APPROVED, "Approved");

    @BeforeEach
    void setup() {
        student.setId(3L);
        student.setRole(Role.STUDENT);
        var admin = new UserEntity();
        admin.setId(1L);
        admin.setRole(Role.ADMIN);
        when(users.findByEmail("admin")).thenReturn(Optional.of(admin));
        when(users.findForUpdateById(3L)).thenReturn(Optional.of(student));
        when(applications.findForUpdateById(5L))
                .thenReturn(Optional.of(new InstructorApplication(student, "Teaching")));
    }

    @Test
    void approvalIsFinalAndInvalidatesStudentToken() {
        var result = service.review(5L, approval, () -> "admin");
        assertEquals(InstructorApplication.Status.APPROVED, result.status());
        assertNotNull(result.reviewedAt());
        assertEquals(Role.INSTRUCTOR, student.getRole());
        assertEquals(1, student.getTokenVersion());
        assertThrows(ResponseStatusException.class, () -> service.review(5L, approval, () -> "admin"));
    }

    @Test
    void rejectionPreservesStudentRole() {
        var review = new AccountDto.Review(AccountDto.Decision.REJECTED, "Add teaching experience");
        var result = service.review(5L, review, () -> "admin");
        assertEquals(InstructorApplication.Status.REJECTED, result.status());
        assertEquals(Role.STUDENT, student.getRole());
        assertEquals(0, student.getTokenVersion());
    }

    @Test
    void suspendedApplicantCannotBePromoted() {
        student.changeSuspension(true);
        assertThrows(ResponseStatusException.class, () -> service.review(5L, approval, () -> "admin"));
        assertEquals(Role.STUDENT, student.getRole());
    }
}
