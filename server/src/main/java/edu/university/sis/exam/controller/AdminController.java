package edu.university.sis.exam.controller;

import edu.university.sis.exam.dto.PublishRequest;
import edu.university.sis.exam.dto.ReviewDecisionRequest;
import edu.university.sis.exam.dto.SubmissionSummaryDto;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.SubmissionStatus;
import edu.university.sis.exam.repository.UserRepository;
import edu.university.sis.exam.service.ResultWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Administrator Operations", description = "Review, Approval/Rejection & Scheduled Result Publication")
public class AdminController {

    private final UserRepository userRepository;
    private final ResultWorkflowService workflowService;

    @GetMapping("/submissions")
    @Operation(summary = "List all result submissions (optionally filtered by status: PENDING, APPROVED, REJECTED, SCHEDULED, PUBLISHED)")
    public ResponseEntity<List<SubmissionSummaryDto>> getAllSubmissions(
            @RequestParam(required = false) SubmissionStatus status) {
        return ResponseEntity.ok(workflowService.getAllSubmissionsForAdmin(status));
    }

    @GetMapping("/submissions/{id}")
    @Operation(summary = "Inspect individual student marks, calculated grades, and audit trail of a submission")
    public ResponseEntity<SubmissionSummaryDto> getSubmissionDetails(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User admin = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.getSubmissionDetails(id, admin));
    }

    @PostMapping("/submissions/{id}/approve")
    @Operation(summary = "Approve a PENDING submission (status -> APPROVED)")
    public ResponseEntity<SubmissionSummaryDto> approveSubmission(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        User admin = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.approveSubmission(admin, id));
    }

    @PostMapping("/submissions/{id}/reject")
    @Operation(summary = "Reject a PENDING submission with a mandatory reason (status -> REJECTED)")
    public ResponseEntity<SubmissionSummaryDto> rejectSubmission(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestBody ReviewDecisionRequest request) {
        User admin = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.rejectSubmission(admin, id, request.getRejectionReason()));
    }

    @PostMapping("/submissions/{id}/publish")
    @Operation(summary = "Publish an APPROVED submission immediately or schedule a future release date/time")
    public ResponseEntity<SubmissionSummaryDto> publishOrSchedule(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id,
            @RequestBody PublishRequest request) {
        User admin = getCurrentUser(userDetails);
        return ResponseEntity.ok(workflowService.publishOrScheduleSubmission(admin, id, request));
    }

    private User getCurrentUser(UserDetails userDetails) {
        return userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
    }
}
