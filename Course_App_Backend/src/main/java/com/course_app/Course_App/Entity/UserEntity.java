package com.course_app.Course_App.Entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import lombok.Data;
import lombok.ToString;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Data
@Table(name = "users") // Explicitly name the table
public class UserEntity {

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String email;
    @ToString.Exclude
    @Column(nullable = false)
    private String password;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private Role role;
    @Column(unique= true, nullable=false)
    private String username;

    @Column(length = 120)
    private String displayName;

    @Column(length = 1000)
    private String bio;

    @Column(nullable = false)
    private boolean suspended;

    @Column(nullable = false)
    private long tokenVersion;

    @Column(nullable = false)
    private boolean formerStudent;

    public boolean canAccessLearning() {
        return !suspended && (role == Role.STUDENT || (role == Role.INSTRUCTOR && formerStudent));
    }

    public void approveInstructor() {
        if (role != Role.STUDENT || suspended) throw new IllegalStateException();
        formerStudent = true;
        role = Role.INSTRUCTOR;
        tokenVersion++;
    }

    public void changeSuspension(boolean value) {
        if (role == Role.ADMIN) throw new IllegalStateException();
        if (suspended != value) {
            suspended = value;
            tokenVersion++;
        }
    }

}
