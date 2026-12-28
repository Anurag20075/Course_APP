package com.course_app.Course_App.account;

import com.course_app.Course_App.Entity.UserEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "account_status_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountStatusEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private UserEntity user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id")
    private UserEntity admin;
    private boolean suspended;
    @Column(length = 500)
    private String reason;
    @CreationTimestamp
    private LocalDateTime changedAt;

    AccountStatusEvent(UserEntity target, UserEntity admin, String reason) {
        user = target;
        this.admin = admin;
        suspended = target.isSuspended();
        this.reason = reason;
    }
}
