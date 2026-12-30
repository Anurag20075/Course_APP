package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.Entity.UserEntity;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.account.AccountDto.*;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {
    private final UserRepository users;
    private final ApplicationRepository applications;
    private final StatusEventRepository events;
    private final PasswordEncoder passwords;

    @Transactional
    public void changePassword(ChangePassword request, Principal principal) {
        var user = current(principal, true);
        if (!passwords.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Incorrect current password");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw conflict("Choose a different password");
        }
        user.setPassword(passwords.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
    }

    public Profile me(Principal principal) {
        return profile(current(principal, false));
    }

    @Transactional
    public Profile edit(EditProfile request, Principal principal) {
        var user = current(principal, true);
        user.setDisplayName(request.displayName().strip());
        user.setBio(request.bio() == null ? null : request.bio().strip());
        return profile(user);
    }

    @Transactional
    public Application apply(Apply request, Principal principal) {
        var user = current(principal, true);
        if (user.getRole() != Role.STUDENT) throw new AccessDeniedException("Student required");
        if (applications.existsByApplicantIdAndStatus(user.getId(), InstructorApplication.Status.PENDING)) {
            throw conflict("Application already pending");
        }
        return view(applications.saveAndFlush(new InstructorApplication(user, request.motivation().strip())));
    }

    public Results<Application> mine(int page, int size, Principal principal) {
        var user = current(principal, false);
        return Results.of(applications.findByApplicantId(user.getId(), page(page, size)).map(this::view));
    }

    public Results<Application> queue(InstructorApplication.Status status, int page, int size, Principal principal) {
        admin(principal);
        return Results.of(applications.findByStatus(status, page(page, size)).map(this::view));
    }

    @Transactional
    public Application review(Long id, Review request, Principal principal) {
        var admin = admin(principal);
        var application = applications.findForUpdateById(id).orElseThrow(AccountService::missing);
        if (application.getStatus() != InstructorApplication.Status.PENDING) {
            throw conflict("Application already reviewed");
        }
        Long applicantId = application.getApplicant().getId();
        if (applicantId.equals(admin.getId())) throw new AccessDeniedException("Self approval forbidden");
        var applicant = users.findForUpdateById(applicantId).orElseThrow(AccountService::missing);
        if (request.decision() == Decision.APPROVED) {
            if (applicant.isSuspended() || applicant.getRole() != Role.STUDENT) {
                throw conflict("Only active students can be approved");
            }
            applicant.approveInstructor();
        }
        application.review(admin, request);
        return view(application);
    }

    public Results<Profile> list(String q, Role role, Boolean suspended, int page, int size, Principal principal) {
        admin(principal);
        if (q.length() > 255) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text too long");
        return Results.of(users.search(q.strip(), role, suspended, page(page, size)).map(this::profile));
    }

    public Profile get(Long id, Principal principal) {
        admin(principal);
        return profile(users.findById(id).orElseThrow(AccountService::missing));
    }

    @Transactional
    public Profile status(Long id, StatusChange request, Principal principal) {
        var admin = admin(principal);
        var user = users.findForUpdateById(id).orElseThrow(AccountService::missing);
        if (user.getRole() == Role.ADMIN || id.equals(admin.getId())) {
            throw new AccessDeniedException("Administrator accounts are protected");
        }
        if (user.isSuspended() != request.suspended()) {
            user.changeSuspension(request.suspended());
            events.save(new AccountStatusEvent(user, admin, request.reason().strip()));
        }
        return profile(user);
    }

    public Results<Event> history(Long id, int page, int size, Principal principal) {
        admin(principal);
        if (!users.existsById(id)) throw missing();
        return Results.of(events.findByUserId(id, page(page, size)).map(e ->
                new Event(e.getAdmin().getId(), e.isSuspended(), e.getReason(), e.getChangedAt())));
    }

    public Dashboard dashboard(Principal principal) {
        admin(principal);
        return users.dashboard();
    }

    private UserEntity current(Principal principal, boolean lock) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        var user = lock ? users.findForUpdateByEmail(principal.getName()) : users.findByEmail(principal.getName());
        return user.filter(u -> !u.isSuspended()).orElseThrow(() -> new AccessDeniedException("Access denied"));
    }

    private UserEntity admin(Principal principal) {
        var user = current(principal, false);
        if (user.getRole() != Role.ADMIN) throw new AccessDeniedException("Administrator required");
        return user;
    }

    private PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return PageRequest.of(page, size, Sort.by("id").descending());
    }

    private Profile profile(UserEntity user) {
        return new Profile(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                user.getDisplayName(), user.getBio(), user.isSuspended(), user.canAccessLearning(), user.getCreatedAt());
    }

    private Application view(InstructorApplication a) {
        return new Application(a.getId(), a.getApplicant().getId(), a.getApplicant().getUsername(),
                a.getMotivation(), a.getStatus(), a.getSubmittedAt(), a.getReviewedAt(), a.getFeedback());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }
}
