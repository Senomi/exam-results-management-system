import React from 'react';
import { X, History, FileSpreadsheet } from 'lucide-react';

export default function SubmissionDetailsModal({ submission, onClose }) {
  if (!submission) return null;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="card-header">
          <div className="card-title">
            <FileSpreadsheet size={20} />
            <span>Submission Details: {submission.submissionReference}</span>
          </div>
          <button className="btn btn-outline btn-sm" onClick={onClose}>
            <X size={16} /> Close
          </button>
        </div>

        <div className="grid-2" style={{ marginBottom: '1rem', fontSize: '0.9rem' }}>
          <div><strong>Course:</strong> {submission.courseCode} – {submission.courseName}</div>
          <div><strong>Status:</strong> <span className={`badge badge-${submission.status}`}>{submission.status}</span></div>
          <div><strong>Academic Year:</strong> {submission.academicYear} (Semester {submission.semester})</div>
          <div><strong>Exam Type:</strong> {submission.examType}</div>
          <div><strong>Lecturer:</strong> {submission.lecturerName} ({submission.lecturerStaffId})</div>
          <div><strong>Source File:</strong> {submission.originalFileName}</div>
          {submission.scheduledPublishAt && (
            <div><strong>Scheduled Release:</strong> {new Date(submission.scheduledPublishAt).toLocaleString()}</div>
          )}
          {submission.publishedAt && (
            <div><strong>Published At:</strong> {new Date(submission.publishedAt).toLocaleString()}</div>
          )}
        </div>

        {submission.rejectionReason && (
          <div className="alert alert-error">
            <strong>Administrator Rejection Reason:</strong> {submission.rejectionReason}
          </div>
        )}

        <h4 style={{ margin: '1rem 0 0.5rem' }}>Student Marks &amp; Calculated Grades ({submission.records?.length || 0})</h4>
        <div style={{ overflowX: 'auto' }}>
          <table>
            <thead>
              <tr>
                <th>Reg. Number</th>
                <th>Student Name</th>
                <th>Marks</th>
                <th>Grade</th>
                <th>Grade Point</th>
                <th>Exam Date</th>
              </tr>
            </thead>
            <tbody>
              {submission.records?.map((rec) => (
                <tr key={rec.id}>
                  <td><strong>{rec.studentRegNo}</strong></td>
                  <td>{rec.studentName}</td>
                  <td>{rec.marks.toFixed(1)}</td>
                  <td><strong>{rec.grade}</strong></td>
                  <td>{rec.gradePoint.toFixed(1)}</td>
                  <td>{rec.examinationDate || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {submission.auditLogs && submission.auditLogs.length > 0 && (
          <>
            <h4 style={{ margin: '1.25rem 0 0.5rem', display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
              <History size={16} /> Workflow Audit Trail
            </h4>
            <table>
              <thead>
                <tr>
                  <th>Timestamp</th>
                  <th>Transition</th>
                  <th>Actor</th>
                  <th>Remarks</th>
                </tr>
              </thead>
              <tbody>
                {submission.auditLogs.map((log) => (
                  <tr key={log.id}>
                    <td>{new Date(log.actionTimestamp).toLocaleString()}</td>
                    <td>{log.previousStatus ? `${log.previousStatus} → ` : ''}{log.newStatus}</td>
                    <td>{log.actorName} ({log.actorRole})</td>
                    <td>{log.remarks}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </>
        )}
      </div>
    </div>
  );
}
