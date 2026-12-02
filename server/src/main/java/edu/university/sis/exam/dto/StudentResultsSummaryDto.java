package edu.university.sis.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class StudentResultsSummaryDto {
    private String studentName;
    private String registrationNumber;
    private String department;
    private Double gpa;
    private Integer totalCreditsCompleted;
    private List<ExamRecordDto> results;
}
