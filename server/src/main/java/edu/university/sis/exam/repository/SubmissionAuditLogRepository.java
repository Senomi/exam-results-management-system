package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.ResultSubmission;
import edu.university.sis.exam.entity.SubmissionAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionAuditLogRepository extends JpaRepository<SubmissionAuditLog, Long> {
    List<SubmissionAuditLog> findBySubmissionOrderByActionTimestampAsc(ResultSubmission submission);
}
