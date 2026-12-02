import React from 'react';
import { useAuth } from '../context/AuthContext';
import { GraduationCap, LogOut } from 'lucide-react';

export default function Navbar() {
  const { user, logout } = useAuth();
  if (!user) return null;

  return (
    <header className="navbar">
      <div className="navbar-brand">
        <GraduationCap size={26} />
        <span>University SIS — Examination Results &amp; Publication</span>
      </div>
      <div className="navbar-user">
        <span>{user.fullName}</span>
        <span className="role-pill">{user.role}</span>
        <button className="btn btn-outline btn-sm" onClick={logout}>
          <LogOut size={15} /> Logout
        </button>
      </div>
    </header>
  );
}
