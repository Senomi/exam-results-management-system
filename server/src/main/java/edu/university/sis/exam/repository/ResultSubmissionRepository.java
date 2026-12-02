package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.ResultSubmission;
import edu.university.sis.exam.entity.User;
import edu.university.sis.exam.enums.SubmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ResultSubmissionRepository extends JpaRepository<ResultSubmission, Long> {
    List<ResultSubmission> findBySubmittedByOrderByUploadedAtDesc(User lecturer);
    List<ResultSubmission> findAllByOrderByUploadedAtDesc();
    List<ResultSubmission> findByStatusOrderBySubmittedAtDesc(SubmissionStatus status);
    List<ResultSubmission> findByStatusAndScheduledPublishAtLessThanEqual(
            SubmissionStatus status, LocalDateTime now);
}
