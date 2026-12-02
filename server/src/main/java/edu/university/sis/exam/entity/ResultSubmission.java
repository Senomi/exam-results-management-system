package edu.university.sis.exam.entity;

import edu.university.sis.exam.enums.ExamType;
import edu.university.sis.exam.enums.SubmissionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "result_submissions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ResultSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 40)
    private String submissionReference; // e.g., SUB-2026-CS301-8492

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "lecturer_id", nullable = false)
    private User submittedBy;

    @Column(nullable = false, length = 20)
    private String academicYear;

    @Column(nullable = false)
    private Integer semester;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamType examType;

    @Column(nullable = false)
    private String originalFileName;

    @Column(nullable = false)
    private Integer totalRecords;

    @Column(nullable = false)
    private Integer validRecords;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    private LocalDateTime submittedAt;

    // Review / Approval / Rejection fields
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    private LocalDateTime reviewedAt;

    @Column(length = 500)
    private String rejectionReason;

    // Publication & Scheduling fields
    private LocalDateTime scheduledPublishAt;

    private LocalDateTime publishedAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "published_by_id")
    private User publishedBy;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<ExamResultRecord> records = new ArrayList<>();
}
