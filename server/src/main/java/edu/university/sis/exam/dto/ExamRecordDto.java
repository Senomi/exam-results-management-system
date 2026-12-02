package edu.university.sis.exam.dto;

import edu.university.sis.exam.enums.ExamType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ExamRecordDto {
    private Long id;
    private String studentRegNo;
    private String studentName;
    private String courseCode;
    private String courseName;
    private Integer credits;
    private ExamType examType;
    private String academicYear;
    private Integer semester;
    private Double marks;
    private String grade;
    private Double gradePoint;
    private LocalDate examinationDate;
}
