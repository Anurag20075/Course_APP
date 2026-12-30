package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;

public final class AccountDto {
    private AccountDto() {}

    public record EditProfile(@NotBlank @Size(max = 120) String displayName, @Size(max = 1000) String bio) {}
    public record ChangePassword(@NotBlank @Size(max = 72) String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72) String newPassword) {
        @AssertTrue
        public boolean isWithinPasswordLimit() {
            return fits(currentPassword) && fits(newPassword);
        }

        private static boolean fits(String value) {
            return value == null || value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
        }

        @Override public String toString() { return "ChangePassword[redacted]"; }
    }
    public record Apply(@NotBlank @Size(max = 2000) String motivation) {}
    public record Review(@NotNull Decision decision, @Size(max = 500) String feedback) {}
    public enum Decision { APPROVED, REJECTED }
    public record StatusChange(@NotNull Boolean suspended, @NotBlank @Size(max = 500) String reason) {}

    public record Profile(Long id, String username, String email, Role role, String displayName, String bio,
                          boolean suspended, boolean learningAccess, LocalDateTime createdAt) {}
    public record Application(Long id, Long applicantId, String username, String motivation,
                              InstructorApplication.Status status, LocalDateTime submittedAt,
                              LocalDateTime reviewedAt, String feedback) {}
    public record Event(Long adminId, boolean suspended, String reason, LocalDateTime changedAt) {}
    public record Results<T>(List<T> items, int page, int size, long total, int totalPages) {
        public static <T> Results<T> of(Page<T> rows) {
            return new Results<>(rows.getContent(), rows.getNumber(), rows.getSize(),
                    rows.getTotalElements(), rows.getTotalPages());
        }
    }

    public record Dashboard(long users, long students, long instructors, long admins, long suspendedUsers,
                            long pendingApplications, long courses, long publishedCourses, long activeEnrollments,
                            long completedEnrollments, long publishedQuizzes, long validCertificates) {}
}
