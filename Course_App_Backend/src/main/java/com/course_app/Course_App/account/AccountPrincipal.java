package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.Entity.UserEntity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public final class AccountPrincipal extends User {
    private final long tokenVersion;

    public AccountPrincipal(UserEntity account) {
        super(account.getEmail(), account.getPassword(), !account.isSuspended(), true, true, true,
                AuthorityUtils.commaSeparatedStringToAuthorityList("ROLE_" + account.getRole().name()
                        + (account.getRole() == Role.INSTRUCTOR && account.canAccessLearning()
                                ? ",PRIOR_LEARNING" : "")));
        tokenVersion = account.getTokenVersion();
    }

    public long tokenVersion() {
        return tokenVersion;
    }
}
