import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { GraduationCap, LogIn } from 'lucide-react';

export default function LoginPage() {
  const [username, setUsername] = useState('lec.perera');
  const [password, setPassword] = useState('password123');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const user = await login(username, password);
      if (user.role === 'LECTURER') navigate('/lecturer');
      else if (user.role === 'ADMIN') navigate('/admin');
      else navigate('/student');
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please verify credentials.');
    } finally {
      setLoading(false);
    }
  };

  const quickFill = (user) => {
    setUsername(user);
    setPassword('password123');
  };

  return (
    <div className="login-wrapper">
      <div className="login-card">
        <div style={{ textAlign: 'center', marginBottom: '1.5rem' }}>
          <GraduationCap size={42} color="#1e3a8a" />
          <h2 style={{ marginTop: '0.5rem', color: '#0f172a' }}>University SIS Portal</h2>
          <p style={{ color: '#64748b', fontSize: '0.9rem' }}>
            Examination Results &amp; Publication Management
          </p>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>SIS Username</label>
            <input
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
            />
          </div>

          <div className="form-group">
            <label>Password</label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>

          <button className="btn btn-primary" style={{ width: '100%', marginTop: '0.5rem' }} disabled={loading}>
            <LogIn size={17} /> {loading ? 'Signing in...' : 'Sign In to SIS'}
          </button>
        </form>

        <div className="demo-box">
          <div style={{ fontWeight: 600, marginBottom: '0.35rem' }}>Quick Demo Accounts (Password: password123):</div>
          <span className="demo-chip" onClick={() => quickFill('lec.perera')}>Lecturer (Dr. Perera)</span>
          <span className="demo-chip" onClick={() => quickFill('lec.silva')}>Lecturer (Prof. Silva)</span>
          <span className="demo-chip" onClick={() => quickFill('admin.exam')}>Exam Admin</span>
          <span className="demo-chip" onClick={() => quickFill('stu.2022001')}>Student (SC/2022/001)</span>
          <span className="demo-chip" onClick={() => quickFill('stu.2022002')}>Student (SC/2022/002)</span>
        </div>
      </div>
    </div>
  );
}
