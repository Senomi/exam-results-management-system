package edu.university.sis.exam.service;

import edu.university.sis.exam.dto.*;
import edu.university.sis.exam.entity.*;
import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.SubmissionStatus;
import edu.university.sis.exam.exception.BusinessException;
import edu.university.sis.exam.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResultWorkflowService {

    private final CourseRepository courseRepository;
    private final ResultSubmissionRepository submissionRepository;
    private final ExamResultRecordRepository recordRepository;
    private final SubmissionAuditLogRepository auditLogRepository;
    private final ExcelProcessingService excelProcessingService;

    // ==========================================
    // LECTURER WORKFLOWS
    // ==========================================

    @Transactional
    public UploadResponseDto uploadAndValidateMarks(
            User lecturer,
            Long courseId,
            String academicYear,
            Integer semester,
            ExamType examType,
            MultipartFile file) {

        if (courseId == null) {
            throw new BusinessException("A course must be selected.");
        }

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessException("Selected course/module does not exist", HttpStatus.NOT_FOUND));

        // Verify lecturer has permission to submit results for this course
        if (lecturer == null || lecturer.getId() == null || course.getAssignedLecturer() == null
                || !course.getAssignedLecturer().getId().equals(lecturer.getId())) {
            throw new BusinessException(
                    "Access Denied: You are not the assigned lecturer for " + course.getCourseCode() + " (" + course.getCourseName() + ")",
                    HttpStatus.FORBIDDEN);
        }

        if (examType == null) {
            throw new BusinessException("An examination type must be selected.");
        }

        if (semester == null || (semester != 1 && semester != 2)) {
            throw new BusinessException("Invalid semester. Must be 1 or 2.");
        }

        if (!isValidAcademicYear(academicYear)) {
            throw new BusinessException("Invalid academic year. Expected consecutive years in YYYY/YYYY format (e.g., 2025/2026)");
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Please upload a non-empty Excel file.");
        }

        String originalFileName = file.getOriginalFilename();
        if (originalFileName != null && originalFileName.length() > 255) {
            throw new BusinessException("The uploaded file name must not exceed 255 characters.");
        }

        LocalDateTime uploadedAt = LocalDateTime.now();
        String courseCodePrefix = course.getCourseCode()
                .substring(0, Math.min(course.getCourseCode().length(), 6));
        String randomSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 24).toUpperCase();
        String reference = "SUB-" + uploadedAt.getYear() + "-" + courseCodePrefix + "-" + randomSuffix;

        ResultSubmission submission = ResultSubmission.builder()
                .submissionReference(reference)
                .course(course)
                .submittedBy(lecturer)
                .academicYear(academicYear)
                .semester(semester)
                .examType(examType)
                .originalFileName(originalFileName)
                .status(SubmissionStatus.DRAFT)
                .uploadedAt(uploadedAt)
                .totalRecords(0)
                .validRecords(0)
                .build();

        ExcelProcessingService.ExcelParseResult parseResult = excelProcessingService.parseAndValidateExcel(
                file, course, academicYear, semester, examType, submission);

        // Enforce strict validation: if any row has errors, do not silently accept invalid batch
        if (!parseResult.errors().isEmpty()) {
            return UploadResponseDto.builder()
                    .success(false)
                    .message("Validation failed for " + parseResult.errors().size() + " row(s). Please correct the errors in your Excel file and re-upload.")
                    .totalRowsRead(parseResult.totalRowsRead())
                    .validRowCount(parseResult.validRecords().size())
                    .invalidRowCount(parseResult.errors().size())
                    .errors(parseResult.errors())
                    .draftSubmission(null)
                    .build();
        }

        submission.setTotalRecords(parseResult.totalRowsRead());
        submission.setValidRecords(parseResult.validRecords().size());
        submission.getRecords().addAll(parseResult.validRecords());

        ResultSubmission saved = submissionRepository.save(submission);

        recordAudit(saved, null, SubmissionStatus.DRAFT, lecturer,
                "Uploaded and validated " + saved.getValidRecords() + " records from " + file.getOriginalFilename());

        return UploadResponseDto.builder()
                .success(true)
                .message("All " + saved.getValidRecords() + " records validated and grades calculated successfully. Review and submit for approval.")
                .totalRowsRead(parseResult.totalRowsRead())
                .validRowCount(parseResult.validRecords().size())
                .invalidRowCount(0)
                .errors(List.of())
                .draftSubmission(mapToSummaryDto(saved, true))
                .build();
    }

    @Transactional
    public SubmissionSummaryDto submitForApproval(User lecturer, Long submissionId) {
        ResultSubmission submission = getSubmissionOrThrow(submissionId);

        if (!submission.getSubmittedBy().getId().equals(lecturer.getId())) {
            throw new BusinessException("You can only submit your own uploaded result batches", HttpStatus.FORBIDDEN);
        }

        if (submission.getStatus() != SubmissionStatus.DRAFT) {
            throw new BusinessException("Only DRAFT submissions can be submitted for approval. Current status: " + submission.getStatus());
        }

        SubmissionStatus prev = submission.getStatus();
        submission.setStatus(SubmissionStatus.PENDING);
        submission.setSubmittedAt(LocalDateTime.now());

        ResultSubmission saved = submissionRepository.save(submission);
        recordAudit(saved, prev, SubmissionStatus.PENDING, lecturer, "Submitted results to Examination Administrator for review");

        return mapToSummaryDto(saved, true);
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummaryDto> getLecturerSubmissions(User lecturer) {
        return submissionRepository.findBySubmittedByOrderByUploadedAtDesc(lecturer)
                .stream()
                .map(sub -> mapToSummaryDto(sub, false))
                .toList();
    }

    // ==========================================
    // ADMINISTRATOR WORKFLOWS
    // ==========================================

    @Transactional(readOnly = true)
    public List<SubmissionSummaryDto> getAllSubmissionsForAdmin(SubmissionStatus statusFilter) {
        List<ResultSubmission> list = (statusFilter != null)
                ? submissionRepository.findByStatusOrderBySubmittedAtDesc(statusFilter)
                : submissionRepository.findAllByOrderByUploadedAtDesc();

        return list.stream()
                .map(sub -> mapToSummaryDto(sub, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public SubmissionSummaryDto getSubmissionDetails(Long submissionId, User requester) {
        ResultSubmission submission = getSubmissionOrThrow(submissionId);
        // Lecturers can only view their own; Admins can view all
        if (requester.getRole().name().equals("LECTURER")
                && !submission.getSubmittedBy().getId().equals(requester.getId())) {
            throw new BusinessException("Access denied to another lecturer's submission", HttpStatus.FORBIDDEN);
        }
        return mapToSummaryDto(submission, true);
    }

    @Transactional
    public SubmissionSummaryDto approveSubmission(User admin, Long submissionId) {
        ResultSubmission submission = getSubmissionOrThrow(submissionId);

        if (submission.getStatus() != SubmissionStatus.PENDING) {
            throw new BusinessException("Only PENDING submissions can be approved. Current status: " + submission.getStatus());
        }

        SubmissionStatus prev = submission.getStatus();
        submission.setStatus(SubmissionStatus.APPROVED);
        submission.setReviewedBy(admin);
        submission.setReviewedAt(LocalDateTime.now());
        submission.setRejectionReason(null);

        ResultSubmission saved = submissionRepository.save(submission);
        recordAudit(saved, prev, SubmissionStatus.APPROVED, admin, "Examination results verified and approved");

        return mapToSummaryDto(saved, true);
    }

    @Transactional
    public SubmissionSummaryDto rejectSubmission(User admin, Long submissionId, String reason) {
        String normalizedReason = reason == null ? "" : reason.trim();
        if (normalizedReason.isEmpty()) {
            throw new BusinessException("A rejection reason must be provided so the lecturer can make corrections.");
        }
        if (normalizedReason.length() > 500) {
            throw new BusinessException("A rejection reason must not exceed 500 characters.");
        }

        ResultSubmission submission = getSubmissionOrThrow(submissionId);

        if (submission.getStatus() != SubmissionStatus.PENDING) {
            throw new BusinessException("Only PENDING submissions can be rejected. Current status: " + submission.getStatus());
        }

        SubmissionStatus prev = submission.getStatus();
        submission.setStatus(SubmissionStatus.REJECTED);
        submission.setReviewedBy(admin);
        submission.setReviewedAt(LocalDateTime.now());
        submission.setRejectionReason(normalizedReason);

        ResultSubmission saved = submissionRepository.save(submission);
        recordAudit(saved, prev, SubmissionStatus.REJECTED, admin, normalizedReason);

        return mapToSummaryDto(saved, true);
    }

    @Transactional
    public SubmissionSummaryDto publishOrScheduleSubmission(User admin, Long submissionId, PublishRequest request) {
        if (request == null) {
            throw new BusinessException("A publication request is required.");
        }

        ResultSubmission submission = getSubmissionOrThrow(submissionId);

        if (submission.getStatus() != SubmissionStatus.APPROVED && submission.getStatus() != SubmissionStatus.SCHEDULED) {
            throw new BusinessException("Only APPROVED submissions can be published or scheduled. Current status: " + submission.getStatus());
        }

        SubmissionStatus prev = submission.getStatus();

        if (request.isImmediate()) {
            submission.setStatus(SubmissionStatus.PUBLISHED);
            submission.setPublishedAt(LocalDateTime.now());
            submission.setScheduledPublishAt(null);
            submission.setPublishedBy(admin);

            ResultSubmission saved = submissionRepository.save(submission);
            recordAudit(saved, prev, SubmissionStatus.PUBLISHED, admin, "Results published immediately to student portal");
            return mapToSummaryDto(saved, true);
        } else {
            if (request.getScheduledPublishAt() == null) {
                throw new BusinessException("Scheduled publication date and time must be selected.");
            }
            LocalDateTime now = LocalDateTime.now();
            if (!request.getScheduledPublishAt().isAfter(now)) {
                throw new BusinessException("Scheduled publication time must be in the future.");
            }

            submission.setStatus(SubmissionStatus.SCHEDULED);
            submission.setScheduledPublishAt(request.getScheduledPublishAt());
            submission.setPublishedBy(admin);

            ResultSubmission saved = submissionRepository.save(submission);
            recordAudit(saved, prev, SubmissionStatus.SCHEDULED, admin,
                    "Scheduled for automated publication at " + request.getScheduledPublishAt());
            return mapToSummaryDto(saved, true);
        }
    }

    // ==========================================
    // STUDENT WORKFLOWS
    // ==========================================

    @Transactional(readOnly = true)
    public StudentResultsSummaryDto getStudentPublishedResults(User student, String academicYear, Integer semester) {
        if (academicYear != null && !academicYear.isBlank() && !isValidAcademicYear(academicYear)) {
            throw new BusinessException("Invalid academic year filter. Expected consecutive years in YYYY/YYYY format.");
        }
        if (semester != null && (semester != 1 && semester != 2)) {
            throw new BusinessException("Invalid semester filter. Must be 1 or 2.");
        }

        // Strictly queries only PUBLISHED results belonging to the authenticated student
        List<ExamResultRecord> records = recordRepository.findPublishedResultsForStudent(
                student, SubmissionStatus.PUBLISHED, academicYear, semester);

        List<ExamRecordDto> dtoList = records.stream()
                .map(this::mapToRecordDto)
                .toList();

        double totalWeightedPoints = 0.0;
        int totalCredits = 0;
        for (ExamResultRecord r : records) {
            int credits = r.getCourse().getCredits();
            totalWeightedPoints += r.getGradePoint() * credits;
            totalCredits += credits;
        }

        double gpa = totalCredits > 0 ? Math.round((totalWeightedPoints / totalCredits) * 100.0) / 100.0 : 0.0;

        return StudentResultsSummaryDto.builder()
                .studentName(student.getFullName())
                .registrationNumber(student.getRegistrationNumber())
                .department(student.getDepartment())
                .gpa(gpa)
                .totalCreditsCompleted(totalCredits)
                .results(dtoList)
                .build();
    }

    // ==========================================
    // HELPERS & MAPPERS
    // ==========================================

    private ResultSubmission getSubmissionOrThrow(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Submission not found with ID: " + id, HttpStatus.NOT_FOUND));
    }

    private boolean isValidAcademicYear(String academicYear) {
        if (academicYear == null || !academicYear.matches("^\\d{4}/\\d{4}$")) {
            return false;
        }

        int startYear = Integer.parseInt(academicYear.substring(0, 4));
        int endYear = Integer.parseInt(academicYear.substring(5, 9));
        return startYear > 0 && endYear == startYear + 1;
    }

    public void recordAudit(ResultSubmission submission, SubmissionStatus prev, SubmissionStatus next, User actor, String remarks) {
        SubmissionAuditLog log = SubmissionAuditLog.builder()
                .submission(submission)
                .previousStatus(prev)
                .newStatus(next)
                .actorName(actor.getFullName())
                .actorRole(actor.getRole().name())
                .remarks(remarks)
                .actionTimestamp(LocalDateTime.now())
                .build();
        auditLogRepository.save(log);
    }

    public SubmissionSummaryDto mapToSummaryDto(ResultSubmission sub, boolean includeDetails) {
        List<ExamRecordDto> recordDtos = null;
        List<AuditLogDto> auditDtos = null;

        if (includeDetails) {
            recordDtos = recordRepository.findBySubmissionOrderByStudentRegistrationNumberAsc(sub)
                    .stream()
                    .map(this::mapToRecordDto)
                    .toList();

            auditDtos = auditLogRepository.findBySubmissionOrderByActionTimestampAsc(sub)
                    .stream()
                    .map(log -> AuditLogDto.builder()
                            .id(log.getId())
                            .previousStatus(log.getPreviousStatus())
                            .newStatus(log.getNewStatus())
                            .actorName(log.getActorName())
                            .actorRole(log.getActorRole())
                            .remarks(log.getRemarks())
                            .actionTimestamp(log.getActionTimestamp())
                            .build())
                    .toList();
        }

        return SubmissionSummaryDto.builder()
                .id(sub.getId())
                .submissionReference(sub.getSubmissionReference())
                .courseCode(sub.getCourse().getCourseCode())
                .courseName(sub.getCourse().getCourseName())
                .lecturerName(sub.getSubmittedBy().getFullName())
                .lecturerStaffId(sub.getSubmittedBy().getStaffId())
                .academicYear(sub.getAcademicYear())
                .semester(sub.getSemester())
                .examType(sub.getExamType())
                .originalFileName(sub.getOriginalFileName())
                .totalRecords(sub.getTotalRecords())
                .validRecords(sub.getValidRecords())
                .status(sub.getStatus())
                .uploadedAt(sub.getUploadedAt())
                .submittedAt(sub.getSubmittedAt())
                .reviewedByName(sub.getReviewedBy() != null ? sub.getReviewedBy().getFullName() : null)
                .reviewedAt(sub.getReviewedAt())
                .rejectionReason(sub.getRejectionReason())
                .scheduledPublishAt(sub.getScheduledPublishAt())
                .publishedAt(sub.getPublishedAt())
                .publishedByName(sub.getPublishedBy() != null ? sub.getPublishedBy().getFullName() : null)
                .records(recordDtos)
                .auditLogs(auditDtos)
                .build();
    }

    private ExamRecordDto mapToRecordDto(ExamResultRecord r) {
        return ExamRecordDto.builder()
                .id(r.getId())
                .studentRegNo(r.getStudent().getRegistrationNumber())
                .studentName(r.getStudent().getFullName())
                .courseCode(r.getCourse().getCourseCode())
                .courseName(r.getCourse().getCourseName())
                .credits(r.getCourse().getCredits())
                .examType(r.getExamType())
                .academicYear(r.getAcademicYear())
                .semester(r.getSemester())
                .marks(r.getMarks())
                .grade(r.getGrade())
                .gradePoint(r.getGradePoint())
                .examinationDate(r.getExaminationDate())
                .build();
    }
}
