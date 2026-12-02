package edu.university.sis.exam.service;

import edu.university.sis.exam.entity.ResultSubmission;
import edu.university.sis.exam.entity.SubmissionAuditLog;
import edu.university.sis.exam.enums.SubmissionStatus;
import edu.university.sis.exam.repository.ResultSubmissionRepository;
import edu.university.sis.exam.repository.SubmissionAuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Periodically checks for SCHEDULED examination submissions whose scheduled publication
 * timestamp has been reached, and transitions them automatically to PUBLISHED.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PublicationSchedulerService {

    private final ResultSubmissionRepository submissionRepository;
    private final SubmissionAuditLogRepository auditLogRepository;

    @Scheduled(fixedRate = 30000) // Runs every 30 seconds
    @Transactional
    public void publishDueScheduledResults() {
        LocalDateTime now = LocalDateTime.now();
        List<ResultSubmission> dueSubmissions =
                submissionRepository.findByStatusAndScheduledPublishAtLessThanEqual(SubmissionStatus.SCHEDULED, now);

        for (ResultSubmission sub : dueSubmissions) {
            sub.setStatus(SubmissionStatus.PUBLISHED);
            sub.setPublishedAt(now);
            submissionRepository.save(sub);

            SubmissionAuditLog audit = SubmissionAuditLog.builder()
                    .submission(sub)
                    .previousStatus(SubmissionStatus.SCHEDULED)
                    .newStatus(SubmissionStatus.PUBLISHED)
                    .actorName("SIS Automated Scheduler")
                    .actorRole("SYSTEM")
                    .remarks("Automatically published at scheduled release time (" + sub.getScheduledPublishAt() + ")")
                    .actionTimestamp(now)
                    .build();
            auditLogRepository.save(audit);

            log.info("Auto-published scheduled submission {} for course {}",
                    sub.getSubmissionReference(), sub.getCourse().getCourseCode());
        }
    }
}
