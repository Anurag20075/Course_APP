package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.account.AccountDto.*;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;

    @GetMapping("/me")
    public Profile me(Principal principal) {
        return service.me(principal);
    }

    @PutMapping("/me")
    public Profile edit(@Valid @RequestBody EditProfile request, Principal principal) {
        return service.edit(request, principal);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePassword request, Principal principal) {
        service.changePassword(request, principal);
    }

    @PostMapping("/me/instructor-applications")
    @ResponseStatus(HttpStatus.CREATED)
    public Application apply(@Valid @RequestBody Apply request, Principal principal) {
        return service.apply(request, principal);
    }

    @GetMapping("/me/instructor-applications")
    public Results<Application> mine(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size, Principal principal) {
        return service.mine(page, size, principal);
    }

    @GetMapping("/admin/instructor-applications")
    public Results<Application> queue(@RequestParam(defaultValue = "PENDING") InstructorApplication.Status status,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size, Principal principal) {
        return service.queue(status, page, size, principal);
    }

    @PutMapping("/admin/instructor-applications/{id}/review")
    public Application review(@PathVariable Long id, @Valid @RequestBody Review request, Principal principal) {
        return service.review(id, request, principal);
    }

    @GetMapping("/admin/users")
    public Results<Profile> users(@RequestParam(defaultValue = "") String q, @RequestParam(required = false) Role role,
                                  @RequestParam(required = false) Boolean suspended,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size, Principal principal) {
        return service.list(q, role, suspended, page, size, principal);
    }

    @GetMapping("/admin/users/{id}")
    public Profile user(@PathVariable Long id, Principal principal) {
        return service.get(id, principal);
    }

    @PutMapping("/admin/users/{id}/status")
    public Profile status(@PathVariable Long id, @Valid @RequestBody StatusChange request, Principal principal) {
        return service.status(id, request, principal);
    }

    @GetMapping("/admin/users/{id}/status-history")
    public Results<Event> history(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size, Principal principal) {
        return service.history(id, page, size, principal);
    }

    @GetMapping("/admin/dashboard")
    public Dashboard dashboard(Principal principal) {
        return service.dashboard(principal);
    }
}
