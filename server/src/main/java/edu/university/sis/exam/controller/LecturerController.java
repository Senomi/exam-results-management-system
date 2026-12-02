package edu.university.sis.exam.controller;

import edu.university.sis.exam.dto.SubmissionSummaryDto;
import edu.university.sis.exam.dto.UploadResponseDto;
import edu.university.sis.exam.entity.Course;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.repository.CourseRepository;
import edu.university.sis.exam.repository.UserRepository;
import edu.university.sis.exam.service.ExcelProcessingService;
import edu.university.sis.exam.service.ResultWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/lecturer")
@RequiredArgsConstructor
@Tag(name = "Lecturer Operations", description = "Excel Upload, Validation, Grade Calculation & Submission")
public class LecturerController {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final ResultWorkflowService workflowService;
    private final ExcelProcessingService excelProcessingService;

    @GetMapping("/courses")
    @Operation(summary = "Get courses assigned to the logged-in lecturer")
    public ResponseEntity<List<Course>> getAssignedCourses(@AuthenticationPrincipal UserDetails userDetails) {
        User lecturer = getCurrentUser(userDetails);
        return ResponseEntity.ok(courseRepository.findByAssignedLecturer(lecturer));
    }

    @GetMapping("/template")
    @Operation(summary = "Download sample Excel mark sheet template for a course")
    public ResponseEntity<byte[]> downloadTemplate(
            @RequestParam(defaultValue = "CS301") String courseCode,
            @RequestParam(defaultValue = "2025/2026") String academicYear,
            @RequestParam(defaultValue = "1") Integer semester,
            @RequestParam(defaultValue = "FINAL") String examType) {

        byte[] content = excelProcessingService.generateTemplateWorkbook(courseCode, academicYear, semester, examType);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + courseCode + "_Marks_Template.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(content);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload Excel file (.xlsx/.xls), validate records, and calculate grades into DRAFT")
    public ResponseEntity<UploadResponseDto> uploadExcelResults(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("courseId") Long courseId,
            @RequestParam("academicYear") String academicYear,
            @RequestParam("semester") Integer semester,
            @RequestParam("examType") ExamType examType,
            @RequestParam("file") MultipartFile file) {

        User lecturer = getCurrentUser(userDetails);
        UploadResponseDto response = workflowService.uploadAndValidateMarks(
                lecturer, courseId, academicYear, semester, examType, file);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/submissions/{id}/submit")
    @Operation(summary = "Submit a validated DRAFT result batch to the Administrator (status -> PENDING)")
    public ResponseEntity<SubmissionSummaryDto> submitForApproval(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User lecturer = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.submitForApproval(lecturer, id));
    }

    @GetMapping("/submissions")
    @Operation(summary = "View submission history for the logged-in lecturer")
    public ResponseEntity<List<SubmissionSummaryDto>> getMySubmissions(
            @AuthenticationPrincipal UserDetails userDetails) {
        User lecturer = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.getLecturerSubmissions(lecturer));
    }

    @GetMapping("/submissions/{id}")
    @Operation(summary = "Inspect detailed records and audit log for a specific submission")
    public ResponseEntity<SubmissionSummaryDto> getSubmissionDetails(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User lecturer = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.getSubmissionDetails(id, lecturer));
    }

    private User getCurrentUser(UserDetails userDetails) {
        return userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
    }
}
