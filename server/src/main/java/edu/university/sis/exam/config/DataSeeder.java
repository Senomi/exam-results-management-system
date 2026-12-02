package edu.university.sis.exam.config;

import edu.university.sis.exam.entity.*;
import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.Role;
import edu.university.sis.exam.enums.SubmissionStatus;
import edu.university.sis.exam.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ResultSubmissionRepository submissionRepository;
    private final SubmissionAuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return;

        String defaultPassword = passwordEncoder.encode("password123");

        // 1. Seed Users
        User lecPerera = userRepository.save(User.builder()
                .username("lec.perera")
                .password(defaultPassword)
                .fullName("Dr. Nimal Perera")
                .email("nimal.perera@university.edu")
                .role(Role.LECTURER)
                .staffId("LEC-101")
                .department("Department of Statistics & Computer Science")
                .build());

        User lecSilva = userRepository.save(User.builder()
                .username("lec.silva")
                .password(defaultPassword)
                .fullName("Prof. Sanduni Silva")
                .email("sanduni.silva@university.edu")
                .role(Role.LECTURER)
                .staffId("LEC-102")
                .department("Department of Statistics & Computer Science")
                .build());

        User adminExam = userRepository.save(User.builder()
                .username("admin.exam")
                .password(defaultPassword)
                .fullName("Kasun Jayawardena (Exam Registrar)")
                .email("exam.registrar@university.edu")
                .role(Role.ADMIN)
                .staffId("ADM-001")
                .department("Examinations Branch")
                .build());

        User stu1 = userRepository.save(User.builder()
                .username("stu.2022001")
                .password(defaultPassword)
                .fullName("Kavindi Wickramasinghe")
                .email("kavindi.001@stu.university.edu")
                .role(Role.STUDENT)
                .registrationNumber("SC/2022/001")
                .department("BSc (Hons) in Computer Science")
                .build());

        User stu2 = userRepository.save(User.builder()
                .username("stu.2022002")
                .password(defaultPassword)
                .fullName("Tharindu Bandara")
                .email("tharindu.002@stu.university.edu")
                .role(Role.STUDENT)
                .registrationNumber("SC/2022/002")
                .department("BSc (Hons) in Computer Science")
                .build());

        User stu3 = userRepository.save(User.builder()
                .username("stu.2022003")
                .password(defaultPassword)
                .fullName("Dilini Fernando")
                .email("dilini.003@stu.university.edu")
                .role(Role.STUDENT)
                .registrationNumber("SC/2022/003")
                .department("BSc (Hons) in Computer Science")
                .build());

        // 2. Seed Courses
        Course cs301 = courseRepository.save(Course.builder()
                .courseCode("CS301")
                .courseName("Software Engineering & Architecture")
                .credits(3)
                .semester(1)
                .department("Department of Statistics & Computer Science")
                .assignedLecturer(lecPerera)
                .build());

        Course cs305 = courseRepository.save(Course.builder()
                .courseCode("CS305")
                .courseName("Database Management Systems")
                .credits(3)
                .semester(1)
                .department("Department of Statistics & Computer Science")
                .assignedLecturer(lecPerera)
                .build());

        Course cs310 = courseRepository.save(Course.builder()
                .courseCode("CS310")
                .courseName("Artificial Intelligence & Machine Learning")
                .credits(4)
                .semester(1)
                .department("Department of Statistics & Computer Science")
                .assignedLecturer(lecSilva)
                .build());

        // 3. Seed Enrollments (2025/2026 Semester 1)
        List<Enrollment> enrollments = List.of(
                Enrollment.builder().student(stu1).course(cs301).academicYear("2025/2026").semester(1).build(),
                Enrollment.builder().student(stu2).course(cs301).academicYear("2025/2026").semester(1).build(),
                Enrollment.builder().student(stu3).course(cs301).academicYear("2025/2026").semester(1).build(),

                Enrollment.builder().student(stu1).course(cs305).academicYear("2025/2026").semester(1).build(),
                Enrollment.builder().student(stu2).course(cs305).academicYear("2025/2026").semester(1).build(),

                Enrollment.builder().student(stu1).course(cs310).academicYear("2025/2026").semester(1).build(),
                Enrollment.builder().student(stu3).course(cs310).academicYear("2025/2026").semester(1).build()
        );
        enrollmentRepository.saveAll(enrollments);

        // 4. Seed One Pre-Published Submission (CS310) so Students can immediately view results
        ResultSubmission publishedSub = ResultSubmission.builder()
                .submissionReference("SUB-2026-CS310-1001")
                .course(cs310)
                .submittedBy(lecSilva)
                .academicYear("2025/2026")
                .semester(1)
                .examType(ExamType.FINAL)
                .originalFileName("CS310_Final_Marks_2026.xlsx")
                .totalRecords(2)
                .validRecords(2)
                .status(SubmissionStatus.PUBLISHED)
                .uploadedAt(LocalDateTime.now().minusDays(3))
                .submittedAt(LocalDateTime.now().minusDays(3).plusHours(1))
                .reviewedBy(adminExam)
                .reviewedAt(LocalDateTime.now().minusDays(2))
                .publishedBy(adminExam)
                .publishedAt(LocalDateTime.now().minusDays(1))
                .build();

        publishedSub.getRecords().add(ExamResultRecord.builder()
                .submission(publishedSub).student(stu1).course(cs310)
                .examType(ExamType.FINAL).academicYear("2025/2026").semester(1)
                .marks(87.0).grade("A+").gradePoint(4.0).examinationDate(LocalDate.of(2026, 11, 10))
                .build());

        publishedSub.getRecords().add(ExamResultRecord.builder()
                .submission(publishedSub).student(stu3).course(cs310)
                .examType(ExamType.FINAL).academicYear("2025/2026").semester(1)
                .marks(72.5).grade("A").gradePoint(4.0).examinationDate(LocalDate.of(2026, 11, 10))
                .build());

        submissionRepository.save(publishedSub);

        auditLogRepository.saveAll(List.of(
                SubmissionAuditLog.builder().submission(publishedSub).previousStatus(null).newStatus(SubmissionStatus.DRAFT)
                        .actorName(lecSilva.getFullName()).actorRole("LECTURER").remarks("Uploaded CS310_Final_Marks_2026.xlsx")
                        .actionTimestamp(LocalDateTime.now().minusDays(3)).build(),
                SubmissionAuditLog.builder().submission(publishedSub).previousStatus(SubmissionStatus.DRAFT).newStatus(SubmissionStatus.PENDING)
                        .actorName(lecSilva.getFullName()).actorRole("LECTURER").remarks("Submitted for admin approval")
                        .actionTimestamp(LocalDateTime.now().minusDays(3).plusHours(1)).build(),
                SubmissionAuditLog.builder().submission(publishedSub).previousStatus(SubmissionStatus.PENDING).newStatus(SubmissionStatus.APPROVED)
                        .actorName(adminExam.getFullName()).actorRole("ADMIN").remarks("Verified and approved")
                        .actionTimestamp(LocalDateTime.now().minusDays(2)).build(),
                SubmissionAuditLog.builder().submission(publishedSub).previousStatus(SubmissionStatus.APPROVED).newStatus(SubmissionStatus.PUBLISHED)
                        .actorName(adminExam.getFullName()).actorRole("ADMIN").remarks("Published to student portal")
                        .actionTimestamp(LocalDateTime.now().minusDays(1)).build()
        ));

        // 5. Seed One Pending Submission (CS305) for Admin Review Demo
        ResultSubmission pendingSub = ResultSubmission.builder()
                .submissionReference("SUB-2026-CS305-2045")
                .course(cs305)
                .submittedBy(lecPerera)
                .academicYear("2025/2026")
                .semester(1)
                .examType(ExamType.FINAL)
                .originalFileName("CS305_Sem1_Results.xlsx")
                .totalRecords(2)
                .validRecords(2)
                .status(SubmissionStatus.PENDING)
                .uploadedAt(LocalDateTime.now().minusHours(5))
                .submittedAt(LocalDateTime.now().minusHours(4))
                .build();

        pendingSub.getRecords().add(ExamResultRecord.builder()
                .submission(pendingSub).student(stu1).course(cs305)
                .examType(ExamType.FINAL).academicYear("2025/2026").semester(1)
                .marks(78.0).grade("A").gradePoint(4.0).examinationDate(LocalDate.of(2026, 11, 14))
                .build());

        pendingSub.getRecords().add(ExamResultRecord.builder()
                .submission(pendingSub).student(stu2).course(cs305)
                .examType(ExamType.FINAL).academicYear("2025/2026").semester(1)
                .marks(63.5).grade("B+").gradePoint(3.3).examinationDate(LocalDate.of(2026, 11, 14))
                .build());

        submissionRepository.save(pendingSub);

        auditLogRepository.saveAll(List.of(
                SubmissionAuditLog.builder().submission(pendingSub).previousStatus(null).newStatus(SubmissionStatus.DRAFT)
                        .actorName(lecPerera.getFullName()).actorRole("LECTURER").remarks("Uploaded CS305_Sem1_Results.xlsx")
                        .actionTimestamp(LocalDateTime.now().minusHours(5)).build(),
                SubmissionAuditLog.builder().submission(pendingSub).previousStatus(SubmissionStatus.DRAFT).newStatus(SubmissionStatus.PENDING)
                        .actorName(lecPerera.getFullName()).actorRole("LECTURER").remarks("Submitted for administrator approval")
                        .actionTimestamp(LocalDateTime.now().minusHours(4)).build()
        ));
    }
}
