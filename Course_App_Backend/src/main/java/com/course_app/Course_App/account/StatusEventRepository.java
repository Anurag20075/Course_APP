package com.course_app.Course_App.account;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusEventRepository extends JpaRepository<AccountStatusEvent, Long> {
    Page<AccountStatusEvent> findByUserId(Long userId, Pageable page);
}
