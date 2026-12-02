package edu.university.sis.exam.controller;

import edu.university.sis.exam.dto.StudentResultsSummaryDto;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.repository.UserRepository;
import edu.university.sis.exam.service.ResultWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
@Tag(name = "Student Portal", description = "Secure Student Access to Published Examination Results")
public class StudentController {

    private final UserRepository userRepository;
    private final ResultWorkflowService workflowService;

    @GetMapping("/results")
    @Operation(summary = "View published examination results for the logged-in student, filterable by academicYear and semester")
    public ResponseEntity<StudentResultsSummaryDto> getMyPublishedResults(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) Integer semester) {

        User student = userRepository.findByUsername(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(workflowService.getStudentPublishedResults(student, academicYear, semester));
    }
}
