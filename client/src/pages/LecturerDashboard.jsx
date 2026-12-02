import React, { useEffect, useState } from 'react';
import axiosClient from '../api/axiosClient';
import Navbar from '../components/Navbar';
import SubmissionDetailsModal from '../components/SubmissionDetailsModal';
import { Upload, Download, Send, CheckCircle2, AlertTriangle, Eye, FileSpreadsheet } from 'lucide-react';

export default function LecturerDashboard() {
  const [courses, setCourses] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [selectedCourseId, setSelectedCourseId] = useState('');
  const [academicYear, setAcademicYear] = useState('2025/2026');
  const [semester, setSemester] = useState(1);
  const [examType, setExamType] = useState('FINAL');
  const [file, setFile] = useState(null);

  const [uploading, setUploading] = useState(false);
  const [uploadResult, setUploadResult] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');
  const [statusMsg, setStatusMsg] = useState('');
  const [inspectedSubmission, setInspectedSubmission] = useState(null);

  useEffect(() => {
    fetchInitialData();
  }, []);

  const fetchInitialData = async () => {
    try {
      const [coursesRes, subsRes] = await Promise.all([
        axiosClient.get('/lecturer/courses'),
        axiosClient.get('/lecturer/submissions'),
      ]);
      setCourses(coursesRes.data);
      if (coursesRes.data.length > 0 && !selectedCourseId) {
        setSelectedCourseId(coursesRes.data[0].id);
      }
      setSubmissions(subsRes.data);
    } catch (err) {
      setErrorMsg('Failed to load lecturer dashboard data.');
    }
  };

  const handleDownloadTemplate = async () => {
    const course = courses.find((c) => String(c.id) === String(selectedCourseId));
    const code = course ? course.courseCode : 'CS301';
    try {
      const res = await axiosClient.get('/lecturer/template', {
        params: { courseCode: code, academicYear, semester, examType },
        responseType: 'blob',
      });
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `${code}_${academicYear.replace('/', '-')}_Template.xlsx`);
      document.body.appendChild(link);
      link.click();
      link.remove();
    } catch (err) {
      setErrorMsg('Could not download Excel template.');
    }
  };

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!file) {
      setErrorMsg('Please choose an .xlsx or .xls file to upload.');
      return;
    }
    setUploading(true);
    setErrorMsg('');
    setStatusMsg('');
    setUploadResult(null);

    const formData = new FormData();
    formData.append('courseId', selectedCourseId);
    formData.append('academicYear', academicYear);
    formData.append('semester', semester);
    formData.append('examType', examType);
    formData.append('file', file);

    try {
      const res = await axiosClient.post('/lecturer/upload', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setUploadResult(res.data);
      if (res.data.success) {
        setFile(null);
        fetchInitialData();
      }
    } catch (err) {
      setErrorMsg(err.response?.data?.message || 'Error processing Excel file.');
    } finally {
      setUploading(false);
    }
  };

  const handleSubmitDraft = async (submissionId) => {
    try {
      await axiosClient.post(`/lecturer/submissions/${submissionId}/submit`);
      setStatusMsg('Results successfully submitted to Examination Administrator for approval.');
      setUploadResult(null);
      fetchInitialData();
    } catch (err) {
      setErrorMsg(err.response?.data?.message || 'Failed to submit results.');
    }
  };

  const handleInspect = async (submissionId) => {
    try {
      const res = await axiosClient.get(`/lecturer/submissions/${submissionId}`);
      setInspectedSubmission(res.data);
    } catch (err) {
      setErrorMsg('Unable to load submission details.');
    }
  };

  return (
    <>
      <Navbar />
      <div className="container">
        {errorMsg && <div className="alert alert-error">{errorMsg}</div>}
        {statusMsg && <div className="alert alert-success">{statusMsg}</div>}

        {/* Upload Card */}
        <div className="card">
          <div className="card-header">
            <div className="card-title">
              <FileSpreadsheet size={20} color="#1e3a8a" />
              <span>Upload Examination Marks (Excel .xlsx / .xls)</span>
            </div>
            <button type="button" className="btn btn-outline btn-sm" onClick={handleDownloadTemplate}>
              <Download size={15} /> Download Sample Excel Template
            </button>
          </div>

          <form onSubmit={handleUpload}>
            <div className="grid-4">
              <div className="form-group">
                <label>Assigned Course / Module</label>
                <select
                  value={selectedCourseId}
                  onChange={(e) => setSelectedCourseId(e.target.value)}
                  required
                >
                  {courses.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.courseCode} – {c.courseName}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label>Academic Year</label>
                <select value={academicYear} onChange={(e) => setAcademicYear(e.target.value)}>
                  <option value="2025/2026">2025/2026</option>
                  <option value="2024/2025">2024/2025</option>
                </select>
              </div>

              <div className="form-group">
                <label>Semester</label>
                <select value={semester} onChange={(e) => setSemester(Number(e.target.value))}>
                  <option value={1}>Semester 1</option>
                  <option value={2}>Semester 2</option>
                </select>
              </div>

              <div className="form-group">
                <label>Examination Type</label>
                <select value={examType} onChange={(e) => setExamType(e.target.value)}>
                  <option value="FINAL">FINAL</option>
                  <option value="MIDTERM">MIDTERM</option>
                  <option value="PRACTICAL">PRACTICAL</option>
                  <option value="REPEAT">REPEAT</option>
                </select>
              </div>
            </div>

            <div className="form-group">
              <label>Examination Mark Sheet (.xlsx or .xls)</label>
              <input
                type="file"
                accept=".xlsx,.xls"
                onChange={(e) => setFile(e.target.files[0])}
              />
            </div>

            <button type="submit" className="btn btn-primary" disabled={uploading}>
              <Upload size={16} /> {uploading ? 'Validating & Calculating Grades...' : 'Upload & Validate Excel'}
            </button>
          </form>
        </div>

        {/* Validation Error Report */}
        {uploadResult && !uploadResult.success && (
          <div className="card" style={{ borderColor: '#fca5a5' }}>
            <div className="card-header">
              <div className="card-title" style={{ color: '#b91c1c' }}>
                <AlertTriangle size={20} />
                <span>Validation Error Report ({uploadResult.invalidRowCount} Invalid Rows of {uploadResult.totalRowsRead})</span>
              </div>
            </div>
            <p style={{ marginBottom: '0.85rem', fontSize: '0.9rem', color: '#7f1d1d' }}>
              {uploadResult.message}
            </p>
            <table>
              <thead>
                <tr>
                  <th>Excel Row #</th>
                  <th>Student Reg. No</th>
                  <th>Course Code</th>
                  <th>Raw Marks</th>
                  <th>Validation Errors</th>
                </tr>
              </thead>
              <tbody>
                {uploadResult.errors.map((err, idx) => (
                  <tr key={idx}>
                    <td><strong>Row {err.rowNumber}</strong></td>
                    <td>{err.studentRegNo}</td>
                    <td>{err.courseCode}</td>
                    <td>{err.rawMarks}</td>
                    <td style={{ color: '#b91c1c' }}>{err.errorMessage}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Validated Draft Preview & Submit */}
        {uploadResult && uploadResult.success && uploadResult.draftSubmission && (
          <div className="card" style={{ borderColor: '#86efac' }}>
            <div className="card-header">
              <div className="card-title" style={{ color: '#15803d' }}>
                <CheckCircle2 size={20} />
                <span>Validated Preview &amp; Calculated Grades ({uploadResult.draftSubmission.submissionReference})</span>
              </div>
              <button
                className="btn btn-success"
                onClick={() => handleSubmitDraft(uploadResult.draftSubmission.id)}
              >
                <Send size={15} /> Submit Results for Admin Approval
              </button>
            </div>
            <p style={{ marginBottom: '0.85rem', fontSize: '0.9rem' }}>{uploadResult.message}</p>
            <table>
              <thead>
                <tr>
                  <th>Reg. Number</th>
                  <th>Student Name</th>
                  <th>Marks</th>
                  <th>Calculated Grade</th>
                  <th>Grade Point</th>
                </tr>
              </thead>
              <tbody>
                {uploadResult.draftSubmission.records.map((r) => (
                  <tr key={r.id}>
                    <td><strong>{r.studentRegNo}</strong></td>
                    <td>{r.studentName}</td>
                    <td>{r.marks.toFixed(1)}</td>
                    <td><strong>{r.grade}</strong></td>
                    <td>{r.gradePoint.toFixed(1)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Submission History */}
        <div className="card">
          <div className="card-header">
            <div className="card-title">My Examination Result Submissions</div>
          </div>
          <div style={{ overflowX: 'auto' }}>
            <table>
              <thead>
                <tr>
                  <th>Reference</th>
                  <th>Course</th>
                  <th>Year / Sem</th>
                  <th>Exam Type</th>
                  <th>Records</th>
                  <th>Uploaded Date</th>
                  <th>Status</th>
                  <th>Feedback / Schedule</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {submissions.length === 0 ? (
                  <tr><td colSpan="9" style={{ textAlign: 'center', color: '#64748b' }}>No submissions yet.</td></tr>
                ) : (
                  submissions.map((sub) => (
                    <tr key={sub.id}>
                      <td><strong>{sub.submissionReference}</strong></td>
                      <td>{sub.courseCode} – {sub.courseName}</td>
                      <td>{sub.academicYear} (S{sub.semester})</td>
                      <td>{sub.examType}</td>
                      <td>{sub.validRecords}</td>
                      <td>{new Date(sub.uploadedAt).toLocaleDateString()}</td>
                      <td><span className={`badge badge-${sub.status}`}>{sub.status}</span></td>
                      <td style={{ maxWidth: '220px', fontSize: '0.82rem' }}>
                        {sub.status === 'REJECTED' && (
                          <span style={{ color: '#b91c1c' }}>Rejected: {sub.rejectionReason}</span>
                        )}
                        {sub.status === 'SCHEDULED' && (
                          <span style={{ color: '#7e22ce' }}>
                            Scheduled: {new Date(sub.scheduledPublishAt).toLocaleString()}
                          </span>
                        )}
                        {sub.status === 'PUBLISHED' && (
                          <span style={{ color: '#15803d' }}>
                            Published {new Date(sub.publishedAt).toLocaleDateString()}
                          </span>
                        )}
                      </td>
                      <td style={{ display: 'flex', gap: '0.4rem' }}>
                        <button className="btn btn-outline btn-sm" onClick={() => handleInspect(sub.id)}>
                          <Eye size={14} /> Inspect
                        </button>
                        {sub.status === 'DRAFT' && (
                          <button className="btn btn-success btn-sm" onClick={() => handleSubmitDraft(sub.id)}>
                            <Send size={14} /> Submit
                          </button>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      <SubmissionDetailsModal
        submission={inspectedSubmission}
        onClose={() => setInspectedSubmission(null)}
      />
    </>
  );
}
