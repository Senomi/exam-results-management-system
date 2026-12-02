import React, { useEffect, useState } from 'react';
import axiosClient from '../api/axiosClient';
import Navbar from '../components/Navbar';
import { Award, BookOpen, Filter } from 'lucide-react';

export default function StudentDashboard() {
  const [summary, setSummary] = useState(null);
  const [academicYear, setAcademicYear] = useState('');
  const [semester, setSemester] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchResults();
  }, [academicYear, semester]);

  const fetchResults = async () => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      if (academicYear) params.academicYear = academicYear;
      if (semester) params.semester = Number(semester);

      const res = await axiosClient.get('/student/results', { params });
      setSummary(res.data);
    } catch (err) {
      setError('Unable to load your published examination results.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <Navbar />
      <div className="container">
        {error && <div className="alert alert-error">{error}</div>}

        {summary && (
          <div className="grid-4" style={{ marginBottom: '1.5rem' }}>
            <div className="stat-card">
              <div className="stat-label">Registration Number</div>
              <div className="stat-value" style={{ fontSize: '1.3rem' }}>{summary.registrationNumber}</div>
            </div>
            <div className="stat-card">
              <div className="stat-label">Degree Programme</div>
              <div className="stat-value" style={{ fontSize: '1.05rem', color: '#0f172a' }}>
                {summary.department}
              </div>
            </div>
            <div className="stat-card">
              <div className="stat-label">Published Credits</div>
              <div className="stat-value">{summary.totalCreditsCompleted}</div>
            </div>
            <div className="stat-card">
              <div className="stat-label">Cumulative / Filtered GPA</div>
              <div className="stat-value" style={{ color: '#16a34a' }}>{summary.gpa.toFixed(2)}</div>
            </div>
          </div>
        )}

        <div className="card">
          <div className="card-header">
            <div className="card-title">
              <Award size={20} color="#1e3a8a" />
              <span>Official Published Examination Results</span>
            </div>

            <div style={{ display: 'flex', gap: '0.65rem', alignItems: 'center' }}>
              <Filter size={16} color="#64748b" />
              <select
                style={{ width: '165px' }}
                value={academicYear}
                onChange={(e) => setAcademicYear(e.target.value)}
              >
                <option value="">All Academic Years</option>
                <option value="2025/2026">2025/2026</option>
                <option value="2024/2025">2024/2025</option>
              </select>

              <select
                style={{ width: '145px' }}
                value={semester}
                onChange={(e) => setSemester(e.target.value)}
              >
                <option value="">All Semesters</option>
                <option value="1">Semester 1</option>
                <option value="2">Semester 2</option>
              </select>
            </div>
          </div>

          {loading ? (
            <p style={{ color: '#64748b' }}>Loading published results...</p>
          ) : (
            <div style={{ overflowX: 'auto' }}>
              <table>
                <thead>
                  <tr>
                    <th>Course Code</th>
                    <th>Course / Module Name</th>
                    <th>Credits</th>
                    <th>Academic Year</th>
                    <th>Semester</th>
                    <th>Exam Type</th>
                    <th>Marks</th>
                    <th>Grade</th>
                    <th>Grade Point</th>
                  </tr>
                </thead>
                <tbody>
                  {summary?.results?.length === 0 ? (
                    <tr>
                      <td colSpan="9" style={{ textAlign: 'center', color: '#64748b', padding: '1.5rem' }}>
                        <BookOpen size={18} style={{ verticalAlign: 'middle', marginRight: '0.4rem' }} />
                        No published examination results found for the selected filter.
                      </td>
                    </tr>
                  ) : (
                    summary?.results?.map((rec) => (
                      <tr key={rec.id}>
                        <td><strong>{rec.courseCode}</strong></td>
                        <td>{rec.courseName}</td>
                        <td>{rec.credits}</td>
                        <td>{rec.academicYear}</td>
                        <td>Semester {rec.semester}</td>
                        <td>{rec.examType}</td>
                        <td>{rec.marks.toFixed(1)}</td>
                        <td>
                          <span className="badge badge-PUBLISHED" style={{ fontSize: '0.85rem' }}>
                            {rec.grade}
                          </span>
                        </td>
                        <td>{rec.gradePoint.toFixed(1)}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </>
  );
}
