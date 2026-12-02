package edu.university.sis.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RowValidationErrorDto {
    private int rowNumber;
    private String studentRegNo;
    private String courseCode;
    private String rawMarks;
    private String errorMessage;
}
