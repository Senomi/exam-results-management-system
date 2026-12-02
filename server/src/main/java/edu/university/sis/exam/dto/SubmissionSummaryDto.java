package edu.university.sis.exam.dto;

import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.SubmissionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class SubmissionSummaryDto {
    private Long id;
    private String submissionReference;
    private String courseCode;
    private String courseName;
    private String lecturerName;
    private String lecturerStaffId;
    private String academicYear;
    private Integer semester;
    private ExamType examType;
    private String originalFileName;
    private Integer totalRecords;
    private Integer validRecords;
    private SubmissionStatus status;
    private LocalDateTime uploadedAt;
    private LocalDateTime submittedAt;
    private String reviewedByName;
    private LocalDateTime reviewedAt;
    private String rejectionReason;
    private LocalDateTime scheduledPublishAt;
    private LocalDateTime publishedAt;
    private String publishedByName;
    private List<ExamRecordDto> records;
    private List<AuditLogDto> auditLogs;
}
