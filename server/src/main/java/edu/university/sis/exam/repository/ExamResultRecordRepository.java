package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.ExamResultRecord;
import edu.university.sis.exam.entity.ResultSubmission;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamResultRecordRepository extends JpaRepository<ExamResultRecord, Long> {

    List<ExamResultRecord> findBySubmissionOrderByStudentRegistrationNumberAsc(ResultSubmission submission);

    @Query("SELECT r FROM ExamResultRecord r " +
           "WHERE r.student = :student " +
           "AND r.submission.status = :status " +
           "AND (:academicYear IS NULL OR :academicYear = '' OR r.academicYear = :academicYear) " +
           "AND (:semester IS NULL OR r.semester = :semester) " +
           "ORDER BY r.academicYear DESC, r.semester DESC, r.course.courseCode ASC")
    List<ExamResultRecord> findPublishedResultsForStudent(
            @Param("student") User student,
            @Param("status") SubmissionStatus status,
            @Param("academicYear") String academicYear,
            @Param("semester") Integer semester);
}
