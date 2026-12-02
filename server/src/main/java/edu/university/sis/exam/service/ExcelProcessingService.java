package edu.university.sis.exam.service;

import edu.university.sis.exam.dto.RowValidationErrorDto;
import edu.university.sis.exam.entity.Course;
import edu.university.sis.exam.entity.ExamResultRecord;
import edu.university.sis.exam.entity.ResultSubmission;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.Role;
import edu.university.sis.exam.exception.BusinessException;
import edu.university.sis.exam.repository.EnrollmentRepository;
import edu.university.sis.exam.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ExcelProcessingService {

    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final GradeCalculationService gradeCalculationService;

    public record ExcelParseResult(
            int totalRowsRead,
            List<ExamResultRecord> validRecords,
            List<RowValidationErrorDto> errors
    ) {}

    public ExcelParseResult parseAndValidateExcel(
            MultipartFile file,
            Course selectedCourse,
            String selectedAcademicYear,
            Integer selectedSemester,
            ExamType selectedExamType,
            ResultSubmission parentSubmission) {

        String filename = file.getOriginalFilename();
        if (filename == null || (!filename.toLowerCase().endsWith(".xlsx") && !filename.toLowerCase().endsWith(".xls"))) {
            throw new BusinessException("Unsupported file format. Please upload an Excel file (.xlsx or .xls).");
        }

        List<ExamResultRecord> validRecords = new ArrayList<>();
        List<RowValidationErrorDto> errors = new ArrayList<>();
        Set<String> seenStudentRegNos = new HashSet<>();
        int totalRowsRead = 0;

        DataFormatter formatter = new DataFormatter();

        try (InputStream is = file.getInputStream(); Workbook workbook = WorkbookFactory.create(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() <= 1) {
                throw new BusinessException("The uploaded Excel file contains no data rows.");
            }

            // Row 0 is expected to be the header row
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isRowEmpty(row, formatter)) {
                    continue;
                }

                totalRowsRead++;
                int excelRowNumber = rowIndex + 1;

                String regNo = getCellString(row.getCell(0), formatter).trim();
                String rowCourseCode = getCellString(row.getCell(1), formatter).trim();
                String rowExamTypeStr = getCellString(row.getCell(2), formatter).trim();
                String rowAcademicYear = getCellString(row.getCell(3), formatter).trim();
                String rowSemesterStr = getCellString(row.getCell(4), formatter).trim();
                String rawMarksStr = getCellString(row.getCell(5), formatter).trim();
                Cell dateCell = row.getCell(6);

                List<String> rowErrors = new ArrayList<>();

                // 1. Check missing required values
                if (regNo.isEmpty()) rowErrors.add("Missing student registration number");
                if (rowCourseCode.isEmpty()) rowErrors.add("Missing course/module code");
                if (rowExamTypeStr.isEmpty()) rowErrors.add("Missing examination type");
                if (rowAcademicYear.isEmpty()) rowErrors.add("Missing academic year");
                if (rowSemesterStr.isEmpty()) rowErrors.add("Missing semester");
                if (rawMarksStr.isEmpty()) rowErrors.add("Missing marks obtained");

                // 2. Duplicate student check within the file
                if (!regNo.isEmpty() && !seenStudentRegNos.add(regNo.toUpperCase())) {
                    rowErrors.add("Duplicate record for student " + regNo + " in Excel file");
                }

                // 3. Validate course code matches selected course
                if (!rowCourseCode.isEmpty() && !rowCourseCode.equalsIgnoreCase(selectedCourse.getCourseCode())) {
                    rowErrors.add("Course code '" + rowCourseCode + "' does not match selected course '" + selectedCourse.getCourseCode() + "'");
                }

                // 4. Validate examination type
                ExamType rowExamType = selectedExamType;
                if (!rowExamTypeStr.isEmpty()) {
                    try {
                        rowExamType = ExamType.valueOf(rowExamTypeStr.toUpperCase());
                        if (rowExamType != selectedExamType) {
                            rowErrors.add("Exam type '" + rowExamTypeStr + "' does not match selected exam type '" + selectedExamType + "'");
                        }
                    } catch (IllegalArgumentException e) {
                        rowErrors.add("Invalid examination type '" + rowExamTypeStr + "' (Allowed: FINAL, MIDTERM, PRACTICAL, QUIZ, REPEAT)");
                    }
                }

                // 5. Validate academic year & semester
                if (!rowAcademicYear.isEmpty() && !rowAcademicYear.equals(selectedAcademicYear)) {
                    rowErrors.add("Academic year '" + rowAcademicYear + "' does not match selected '" + selectedAcademicYear + "'");
                }

                Integer rowSemester = null;
                if (!rowSemesterStr.isEmpty()) {
                    try {
                        rowSemester = Integer.parseInt(rowSemesterStr);
                        if (!rowSemester.equals(selectedSemester)) {
                            rowErrors.add("Semester '" + rowSemester + "' does not match selected semester '" + selectedSemester + "'");
                        }
                    } catch (NumberFormatException e) {
                        rowErrors.add("Invalid semester format '" + rowSemesterStr + "' (Expected 1 or 2)");
                    }
                }

                // 6. Validate marks range (0 - 100)
                Double marks = null;
                if (!rawMarksStr.isEmpty()) {
                    try {
                        marks = Double.parseDouble(rawMarksStr);
                        if (marks < 0.0 || marks > 100.0) {
                            rowErrors.add("Marks (" + marks + ") must be between 0 and 100");
                        }
                    } catch (NumberFormatException e) {
                        rowErrors.add("Marks '" + rawMarksStr + "' is not a valid numeric value");
                    }
                }

                // 7. Parse optional Examination Date
                LocalDate examDate = null;
                if (dateCell != null && !getCellString(dateCell, formatter).trim().isEmpty()) {
                    try {
                        if (dateCell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(dateCell)) {
                            examDate = dateCell.getDateCellValue().toInstant()
                                    .atZone(ZoneId.systemDefault()).toLocalDate();
                        } else {
                            examDate = LocalDate.parse(getCellString(dateCell, formatter).trim());
                        }
                    } catch (DateTimeParseException ex) {
                        rowErrors.add("Invalid examination date format (Expected YYYY-MM-DD)");
                    }
                }

                // 8. Validate student existence and course enrollment
                Optional<User> studentOpt = Optional.empty();
                if (!regNo.isEmpty()) {
                    studentOpt = userRepository.findByRegistrationNumberIgnoreCase(regNo);
                    if (studentOpt.isEmpty() || studentOpt.get().getRole() != Role.STUDENT) {
                        rowErrors.add("Student registration number '" + regNo + "' does not exist in SIS");
                    } else {
                        boolean isEnrolled = enrollmentRepository
                                .findByStudentAndCourseAndAcademicYearAndSemester(
                                        studentOpt.get(), selectedCourse, selectedAcademicYear, selectedSemester)
                                .isPresent();
                        if (!isEnrolled) {
                            rowErrors.add("Student '" + regNo + "' is not registered for " + selectedCourse.getCourseCode()
                                    + " in " + selectedAcademicYear + " Semester " + selectedSemester);
                        }
                    }
                }

                if (!rowErrors.isEmpty()) {
                    errors.add(RowValidationErrorDto.builder()
                            .rowNumber(excelRowNumber)
                            .studentRegNo(regNo.isEmpty() ? "(Blank)" : regNo)
                            .courseCode(rowCourseCode.isEmpty() ? "(Blank)" : rowCourseCode)
                            .rawMarks(rawMarksStr.isEmpty() ? "(Blank)" : rawMarksStr)
                            .errorMessage(String.join("; ", rowErrors))
                            .build());
                } else {
                    // Round marks to 2 decimal places & compute grade
                    double roundedMarks = Math.round(marks * 100.0) / 100.0;
                    GradeCalculationService.GradeOutcome gradeOutcome =
                            gradeCalculationService.calculateGrade(roundedMarks);

                    validRecords.add(ExamResultRecord.builder()
                            .submission(parentSubmission)
                            .student(studentOpt.get())
                            .course(selectedCourse)
                            .examType(rowExamType)
                            .academicYear(selectedAcademicYear)
                            .semester(selectedSemester)
                            .marks(roundedMarks)
                            .grade(gradeOutcome.grade())
                            .gradePoint(gradeOutcome.gradePoint())
                            .examinationDate(examDate)
                            .build());
                }
            }
        } catch (BusinessException be) {
            throw be;
        } catch (Exception e) {
            throw new BusinessException("Failed to read Excel file: " + e.getMessage());
        }

        if (totalRowsRead == 0) {
            throw new BusinessException("The Excel file has headers but no student rows.");
        }

        return new ExcelParseResult(totalRowsRead, validRecords, errors);
    }

    public byte[] generateTemplateWorkbook(String courseCode, String academicYear, Integer semester, String examType) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Exam Results");

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] headers = {
                "Student Registration Number",
                "Course Code",
                "Examination Type",
                "Academic Year",
                "Semester",
                "Marks Obtained",
                "Examination Date (YYYY-MM-DD)"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 28 * 256);
            }

            // Pre-fill sample rows matching enrolled demo students
            String[][] sampleRows = {
                {"SC/2022/001", courseCode, examType, academicYear, String.valueOf(semester), "88.5", "2026-11-15"},
                {"SC/2022/002", courseCode, examType, academicYear, String.valueOf(semester), "74.0", "2026-11-15"}
            };

            for (int r = 0; r < sampleRows.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < sampleRows[r].length; c++) {
                    if (c == 4) {
                        row.createCell(c).setCellValue(Integer.parseInt(sampleRows[r][c]));
                    } else if (c == 5) {
                        row.createCell(c).setCellValue(Double.parseDouble(sampleRows[r][c]));
                    } else {
                        row.createCell(c).setCellValue(sampleRows[r][c]);
                    }
                }
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BusinessException("Could not generate Excel template: " + e.getMessage());
        }
    }

    private boolean isRowEmpty(Row row, DataFormatter formatter) {
        for (int c = 0; c < 7; c++) {
            Cell cell = row.getCell(c);
            if (cell != null && !formatter.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String getCellString(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        return formatter.formatCellValue(cell);
    }
}
