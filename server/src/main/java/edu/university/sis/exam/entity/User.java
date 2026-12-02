package edu.university.sis.exam.entity;

import edu.university.sis.exam.enums.Role;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(unique = true, nullable = false, length = 120)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Populated if role == STUDENT (e.g., "SC/2022/001")
    @Column(unique = true, length = 30)
    private String registrationNumber;

    // Populated if role == LECTURER (e.g., "LEC-104")
    @Column(unique = true, length = 30)
    private String staffId;

    @Column(length = 100)
    private String department;
}
