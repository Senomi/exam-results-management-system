package edu.university.sis.exam.dto;

import edu.university.sis.exam.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data @Builder @AllArgsConstructor
public class AuthResponse {
    private String token;
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private Role role;
    private String registrationNumber;
    private String staffId;
    private String department;
}
