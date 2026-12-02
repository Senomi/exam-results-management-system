package edu.university.sis.exam.entity;

import edu.university.sis.exam.enums.SubmissionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "submission_audit_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SubmissionAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private ResultSubmission submission;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SubmissionStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus newStatus;

    @Column(nullable = false, length = 120)
    private String actorName;

    @Column(nullable = false, length = 30)
    private String actorRole;

    @Column(length = 500)
    private String remarks;

    @Column(nullable = false)
    private LocalDateTime actionTimestamp;
}
