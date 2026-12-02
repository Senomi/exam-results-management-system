package edu.university.sis.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UploadResponseDto {
    private boolean success;
    private String message;
    private int totalRowsRead;
    private int validRowCount;
    private int invalidRowCount;
    private List<RowValidationErrorDto> errors;
    private SubmissionSummaryDto draftSubmission;
}
