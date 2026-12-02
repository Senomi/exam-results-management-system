import React, { useEffect, useState } from 'react';
import axiosClient from '../api/axiosClient';
import Navbar from '../components/Navbar';
import SubmissionDetailsModal from '../components/SubmissionDetailsModal';
import { CheckCircle, XCircle, Send, CalendarClock, Eye, ShieldCheck } from 'lucide-react';

export default function AdminDashboard() {
  const [submissions, setSubmissions] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [inspectedSubmission, setInspectedSubmission] = useState(null);
  const [rejectModalSub, setRejectModalSub] = useState(null);
  const [rejectionReason, setRejectionReason] = useState('');

  const [publishModalSub, setPublishModalSub] = useState(null);
  const [publishImmediate, setPublishImmediate] = useState(true);
  const [scheduledDateTime, setScheduledDateTime] = useState('');

  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    fetchSubmissions();
  }, []);

  const fetchSubmissions = async () => {
    try {
      const res = await axiosClient.get('/admin/submissions');
      setSubmissions(res.data);
    } catch (err) {
      setError('Failed to fetch examination submissions.');
    }
  };

  const handleInspect = async (id) => {
    try {
      const res = await axiosClient.get(`/admin/submissions/${id}`);
      setInspectedSubmission(res.data);
    } catch (err) {
      setError('Failed to load submission records.');
    }
  };

  const handleApprove = async (id) => {
    setError('');
    setMessage('');
    try {
      await axiosClient.post(`/admin/submissions/${id}/approve`);
      setMessage('Submission approved. It is now eligible for immediate or scheduled publication.');
      fetchSubmissions();
    } catch (err) {
      setError(err.response?.data?.message || 'Approval failed.');
    }
  };

  const handleRejectSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await axiosClient.post(`/admin/submissions/${rejectModalSub.id}/reject`, {
        rejectionReason,
      });
      setMessage(`Submission ${rejectModalSub.submissionReference} rejected and returned to lecturer.`);
      setRejectModalSub(null);
      setRejectionReason('');
      fetchSubmissions();
    } catch (err) {
      setError(err.response?.data?.message || 'Rejection failed.');
    }
  };

  const handlePublishSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await axiosClient.post(`/admin/submissions/${publishModalSub.id}/publish`, {
        immediate: publishImmediate,
        scheduledPublishAt: publishImmediate ? null : scheduledDateTime,
      });
      setMessage(
        publishImmediate
          ? `Results for ${publishModalSub.courseCode} published immediately to students.`
          : `Results for ${publishModalSub.courseCode} scheduled for release.`
      );
      setPublishModalSub(null);
      fetchSubmissions();
    } catch (err) {
      setError(err.response?.data?.message || 'Publication action failed.');
    }
  };

  const pendingCount = submissions.filter((s) => s.status === 'PENDING').length;
  const approvedCount = submissions.filter((s) => s.status === 'APPROVED').length;
  const scheduledCount = submissions.filter((s) => s.status === 'SCHEDULED').length;
  const publishedCount = submissions.filter((s) => s.status === 'PUBLISHED').length;
  const visibleSubmissions = statusFilter
    ? submissions.filter((submission) => submission.status === statusFilter)
    : submissions;

  return (
    <>
      <Navbar />
      <div className="container">
        {error && <div className="alert alert-error">{error}</div>}
        {message && <div className="alert alert-success">{message}</div>}

        <div className="grid-4" style={{ marginBottom: '1.5rem' }}>
          <div className="stat-card">
            <div className="stat-label">Pending Review</div>
            <div className="stat-value" style={{ color: '#d97706' }}>{pendingCount}</div>
          </div>
          <div className="stat-card">
            <div className="stat-label">Approved (Ready)</div>
            <div className="stat-value" style={{ color: '#1d4ed8' }}>{approvedCount}</div>
          </div>
          <div className="stat-card">
            <div className="stat-label">Scheduled Release</div>
            <div className="stat-value" style={{ color: '#7e22ce' }}>{scheduledCount}</div>
          </div>
          <div className="stat-card">
            <div className="stat-label">Published</div>
            <div className="stat-value" style={{ color: '#16a34a' }}>{publishedCount}</div>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div className="card-title">
              <ShieldCheck size={20} color="#1e3a8a" />
              <span>Examination Result Submissions &amp; Publication Control</span>
            </div>
            <select
              style={{ width: '210px' }}
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">All Statuses</option>
              <option value="PENDING">PENDING</option>
              <option value="APPROVED">APPROVED</option>
              <option value="REJECTED">REJECTED</option>
              <option value="SCHEDULED">SCHEDULED</option>
              <option value="PUBLISHED">PUBLISHED</option>
            </select>
          </div>

          <div style={{ overflowX: 'auto' }}>
            <table>
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Course</th>
                  <th>Lecturer</th>
                  <th>Year / Sem</th>
                  <th>Records</th>
                  <th>Status</th>
                  <th>Schedule / Info</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {visibleSubmissions.map((sub) => (
                  <tr key={sub.id}>
                    <td><strong>{sub.submissionReference}</strong></td>
                    <td>{sub.courseCode} – {sub.courseName}</td>
                    <td>{sub.lecturerName}</td>
                    <td>{sub.academicYear} (S{sub.semester})</td>
                    <td>{sub.validRecords}</td>
                    <td><span className={`badge badge-${sub.status}`}>{sub.status}</span></td>
                    <td style={{ fontSize: '0.82rem' }}>
                      {sub.status === 'SCHEDULED' && (
                        <span>Releases: {new Date(sub.scheduledPublishAt).toLocaleString()}</span>
                      )}
                      {sub.status === 'PUBLISHED' && (
                        <span>Published: {new Date(sub.publishedAt).toLocaleString()}</span>
                      )}
                      {sub.status === 'REJECTED' && (
                        <span style={{ color: '#b91c1c' }}>{sub.rejectionReason}</span>
                      )}
                    </td>
                    <td style={{ display: 'flex', gap: '0.4rem', flexWrap: 'wrap' }}>
                      <button className="btn btn-outline btn-sm" onClick={() => handleInspect(sub.id)}>
                        <Eye size={14} /> Inspect
                      </button>

                      {sub.status === 'PENDING' && (
                        <>
                          <button className="btn btn-success btn-sm" onClick={() => handleApprove(sub.id)}>
                            <CheckCircle size={14} /> Approve
                          </button>
                          <button className="btn btn-danger btn-sm" onClick={() => setRejectModalSub(sub)}>
                            <XCircle size={14} /> Reject
                          </button>
                        </>
                      )}

                      {(sub.status === 'APPROVED' || sub.status === 'SCHEDULED') && (
                        <button
                          className="btn btn-primary btn-sm"
                          onClick={() => {
                            setPublishModalSub(sub);
                            setPublishImmediate(true);
                          }}
                        >
                          <Send size={14} /> Publish / Schedule
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Reject Modal */}
      {rejectModalSub && (
        <div className="modal-backdrop" onClick={() => setRejectModalSub(null)}>
          <div className="modal-box" style={{ maxWidth: '500px' }} onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <div className="card-title" style={{ color: '#b91c1c' }}>
                Reject Submission: {rejectModalSub.submissionReference}
              </div>
            </div>
            <form onSubmit={handleRejectSubmit}>
              <div className="form-group">
                <label>Reason for Rejection (Visible to Lecturer)</label>
                <textarea
                  rows="4"
                  placeholder="Specify discrepancies or missing mark sheet details..."
                  value={rejectionReason}
                  onChange={(e) => setRejectionReason(e.target.value)}
                  required
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem' }}>
                <button type="button" className="btn btn-outline" onClick={() => setRejectModalSub(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-danger">Confirm Rejection</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Publish / Schedule Modal */}
      {publishModalSub && (
        <div className="modal-backdrop" onClick={() => setPublishModalSub(null)}>
          <div className="modal-box" style={{ maxWidth: '500px' }} onClick={(e) => e.stopPropagation()}>
            <div className="card-header">
              <div className="card-title">
                <CalendarClock size={20} /> Publish Results: {publishModalSub.courseCode}
              </div>
            </div>
            <form onSubmit={handlePublishSubmit}>
              <div className="form-group">
                <label>Publication Mode</label>
                <select
                  value={publishImmediate ? 'IMMEDIATE' : 'SCHEDULED'}
                  onChange={(e) => setPublishImmediate(e.target.value === 'IMMEDIATE')}
                >
                  <option value="IMMEDIATE">Immediate Publication (Available Now)</option>
                  <option value="SCHEDULED">Scheduled Publication (Select Date &amp; Time)</option>
                </select>
              </div>

              {!publishImmediate && (
                <div className="form-group">
                  <label>Scheduled Release Date &amp; Time</label>
                  <input
                    type="datetime-local"
                    value={scheduledDateTime}
                    onChange={(e) => setScheduledDateTime(e.target.value)}
                    required
                  />
                </div>
              )}

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.5rem', marginTop: '1rem' }}>
                <button type="button" className="btn btn-outline" onClick={() => setPublishModalSub(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary">
                  {publishImmediate ? 'Publish Now' : 'Confirm Schedule'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <SubmissionDetailsModal
        submission={inspectedSubmission}
        onClose={() => setInspectedSubmission(null)}
      />
    </>
  );
}
