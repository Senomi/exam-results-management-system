package edu.university.sis.exam;

import edu.university.sis.exam.dto.PublishRequest;
import edu.university.sis.exam.dto.StudentResultsSummaryDto;
import edu.university.sis.exam.dto.SubmissionSummaryDto;
import edu.university.sis.exam.dto.UploadResponseDto;
import edu.university.sis.exam.entity.Course;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.SubmissionStatus;
import edu.university.sis.exam.exception.BusinessException;
import edu.university.sis.exam.repository.CourseRepository;
import edu.university.sis.exam.repository.UserRepository;
import edu.university.sis.exam.service.ResultWorkflowService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ExamWorkflowIntegrationTest {

    @Autowired
    private ResultWorkflowService workflowService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Test
    void uploadRejectsInvalidAcademicYearFormat() {
        User lecturer = userRepository.findByUsername("lec.perera").orElseThrow();
        Course cs301 = courseRepository.findByCourseCodeIgnoreCase("CS301").orElseThrow();

        BusinessException invalidFormat = assertThrows(BusinessException.class,
                () -> workflowService.uploadAndValidateMarks(
                        lecturer, cs301.getId(), "2025-2026", 1, ExamType.FINAL, null));
        assertEquals("Invalid academic year. Expected consecutive years in YYYY/YYYY format (e.g., 2025/2026)",
                invalidFormat.getMessage());

        BusinessException invalidYearRange = assertThrows(BusinessException.class,
                () -> workflowService.uploadAndValidateMarks(
                        lecturer, cs301.getId(), "2025/2027", 1, ExamType.FINAL, null));
        assertEquals("Invalid academic year. Expected consecutive years in YYYY/YYYY format (e.g., 2025/2026)",
                invalidYearRange.getMessage());
    }

    @Test
    void uploadRejectsMissingFile() {
        User lecturer = userRepository.findByUsername("lec.perera").orElseThrow();
        Course cs301 = courseRepository.findByCourseCodeIgnoreCase("CS301").orElseThrow();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> workflowService.uploadAndValidateMarks(
                        lecturer, cs301.getId(), "2025/2026", 1, ExamType.FINAL, null));
        assertEquals("Please upload a non-empty Excel file.", exception.getMessage());
    }

    @Test
    void rejectSubmissionRejectsReasonsThatExceedColumnLength() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> workflowService.rejectSubmission(null, null, "x".repeat(501)));
        assertEquals("A rejection reason must not exceed 500 characters.", exception.getMessage());
    }

    @Test
    void publishOrScheduleRejectsMissingRequest() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> workflowService.publishOrScheduleSubmission(null, null, null));
        assertEquals("A publication request is required.", exception.getMessage());
    }

    @Test
    void studentResultsRejectInvalidFilters() {
        User student = userRepository.findByUsername("stu.2022001").orElseThrow();

        BusinessException invalidYear = assertThrows(BusinessException.class,
                () -> workflowService.getStudentPublishedResults(student, "2025-2026", 1));
        assertEquals("Invalid academic year filter. Expected consecutive years in YYYY/YYYY format.",
                invalidYear.getMessage());

        BusinessException invalidSemester = assertThrows(BusinessException.class,
                () -> workflowService.getStudentPublishedResults(student, "2025/2026", 3));
        assertEquals("Invalid semester filter. Must be 1 or 2.", invalidSemester.getMessage());
    }

    @Test
    void testEndToEndLecturerAdminStudentWorkflow() throws Exception {
        User lecturer = userRepository.findByUsername("lec.perera").orElseThrow();
        User admin = userRepository.findByUsername("admin.exam").orElseThrow();
        User student = userRepository.findByUsername("stu.2022001").orElseThrow();
        Course cs301 = courseRepository.findByCourseCodeIgnoreCase("CS301").orElseThrow();

        // Build valid Excel workbook in memory
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Marks");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("RegNo");
            header.createCell(1).setCellValue("Course");
            header.createCell(2).setCellValue("ExamType");
            header.createCell(3).setCellValue("AcademicYear");
            header.createCell(4).setCellValue("Semester");
            header.createCell(5).setCellValue("Marks");
            header.createCell(6).setCellValue("ExamDate");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("SC/2022/001");
            r1.createCell(1).setCellValue("CS301");
            r1.createCell(2).setCellValue("FINAL");
            r1.createCell(3).setCellValue("2025/2026");
            r1.createCell(4).setCellValue(1);
            r1.createCell(5).setCellValue(91.0);
            r1.createCell(6).setCellValue("2026-11-20");

            wb.write(out);
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "CS301_Test.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                out.toByteArray()
        );

        // 1. Lecturer Upload -> DRAFT
        UploadResponseDto uploadRes = workflowService.uploadAndValidateMarks(
                lecturer, cs301.getId(), "2025/2026", 1, ExamType.FINAL, file);
        assertTrue(uploadRes.isSuccess());
        assertEquals(SubmissionStatus.DRAFT, uploadRes.getDraftSubmission().getStatus());
        assertEquals("A+", uploadRes.getDraftSubmission().getRecords().get(0).getGrade());

        Long subId = uploadRes.getDraftSubmission().getId();

        // 2. Lecturer Submit -> PENDING
        SubmissionSummaryDto pending = workflowService.submitForApproval(lecturer, subId);
        assertEquals(SubmissionStatus.PENDING, pending.getStatus());

        // 3. Student cannot see CS301 yet
        StudentResultsSummaryDto beforePublish = workflowService.getStudentPublishedResults(student, "2025/2026", 1);
        assertTrue(beforePublish.getResults().stream().noneMatch(r -> r.getCourseCode().equals("CS301")));

        // 4. Admin Approves -> APPROVED
        SubmissionSummaryDto approved = workflowService.approveSubmission(admin, subId);
        assertEquals(SubmissionStatus.APPROVED, approved.getStatus());

        // 5. Admin Publishes Immediately -> PUBLISHED
        PublishRequest pubReq = new PublishRequest();
        pubReq.setImmediate(true);
        SubmissionSummaryDto published = workflowService.publishOrScheduleSubmission(admin, subId, pubReq);
        assertEquals(SubmissionStatus.PUBLISHED, published.getStatus());

        // 6. Student now sees CS301 result
        StudentResultsSummaryDto afterPublish = workflowService.getStudentPublishedResults(student, "2025/2026", 1);
        assertTrue(afterPublish.getResults().stream().anyMatch(r -> r.getCourseCode().equals("CS301") && r.getGrade().equals("A+")));
    }
}
