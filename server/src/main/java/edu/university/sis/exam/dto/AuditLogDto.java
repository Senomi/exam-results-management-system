package edu.university.sis.exam.dto;

import edu.university.sis.exam.enums.SubmissionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuditLogDto {
    private Long id;
    private SubmissionStatus previousStatus;
    private SubmissionStatus newStatus;
    private String actorName;
    private String actorRole;
    private String remarks;
    private LocalDateTime actionTimestamp;
}
