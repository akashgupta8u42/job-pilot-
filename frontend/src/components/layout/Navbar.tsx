import React, { useState, useRef, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext.js';
import { Menu, LogOut, ChevronDown, Sparkles } from 'lucide-react';
import { useLocation, Link } from 'react-router-dom';

export interface NavbarProps {
  onMobileOpen: () => void;
}

const pageTitles: Record<string, { title: string; category: string }> = {
  '/dashboard': { title: 'Command Center', category: 'Placement' },
  '/resumes': { title: 'Resume Intelligence', category: 'Documents' },
  '/jobs': { title: 'Target Opportunities', category: 'Discovery' },
  '/applications': { title: 'Application Pipeline', category: 'Workflow' },
  '/analytics': { title: 'Placement Analytics', category: 'Insights' },
};

export const Navbar: React.FC<NavbarProps> = ({ onMobileOpen }) => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const dropdownRef = useRef<HTMLDivElement>(null);

  const currentPage = pageTitles[location.pathname] || {
    title: 'Workspace',
    category: 'JobPilot',
  };

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target as Node)) {
        setDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const fullName = user
    ? `${user.firstName || ''} ${user.lastName || ''}`.trim() || user.email
    : 'Alex Rivera';

  const initials = user
    ? `${(user.firstName || 'A').charAt(0)}${(user.lastName || 'R').charAt(0)}`.toUpperCase()
    : 'AR';

  return (
    <header className="sticky top-0 z-30 flex h-14 w-full items-center justify-between border-b border-slate-200/80 bg-white/95 backdrop-blur-md px-4 sm:px-6 select-none">
      {/* Left: Mobile Toggle & Context Breadcrumb */}
      <div className="flex items-center space-x-3">
        <button
          onClick={onMobileOpen}
          className="lg:hidden p-1.5 rounded-lg text-slate-500 hover:text-slate-900 hover:bg-slate-100 transition-colors"
          aria-label="Open navigation menu"
        >
          <Menu className="w-4 h-4" />
        </button>

        <div className="flex items-center space-x-2 text-xs">
          <span className="text-slate-400 font-mono text-[11px] hidden sm:inline-block">
            {currentPage.category} /
          </span>
          <span className="font-semibold text-slate-900 tracking-tight">{currentPage.title}</span>
        </div>
      </div>

      {/* Right: Quick actions & Candidate Profile Pill */}
      <div className="flex items-center space-x-3">
        <Link
          to="/jobs"
          className="hidden md:flex items-center gap-1.5 px-3 py-1 rounded-lg bg-slate-100 hover:bg-slate-200/70 border border-slate-200 text-[11px] font-medium text-slate-600 hover:text-slate-900 transition-colors cursor-pointer"
        >
          <Sparkles className="w-3 h-3 text-slate-500" />
          <span>Quick Match Engine</span>
        </Link>

        {/* User Profile Dropdown */}
        <div className="relative" ref={dropdownRef}>
          <button
            onClick={() => setDropdownOpen(!dropdownOpen)}
            className="flex items-center space-x-2 p-1 rounded-lg hover:bg-slate-100 transition-colors cursor-pointer"
          >
            <div className="w-7 h-7 rounded-lg bg-slate-900 text-white flex items-center justify-center text-[11px] font-bold ring-1 ring-slate-200 shadow-subtle">
              {initials}
            </div>
            <div className="hidden md:flex flex-col text-left">
              <span className="text-xs font-semibold text-slate-900 leading-none">{fullName}</span>
            </div>
            <ChevronDown className="w-3 h-3 text-slate-400 hidden md:block" />
          </button>

          {dropdownOpen && (
            <div className="absolute right-0 mt-2 w-52 bg-white rounded-xl shadow-modal border border-slate-200/90 py-1.5 z-50 animate-slide-up text-xs">
              <div className="px-3.5 py-2 border-b border-slate-100">
                <p className="font-semibold text-slate-900 truncate">{fullName}</p>
                <p className="text-[11px] text-slate-500 font-mono truncate">{user?.email}</p>
              </div>

              <div className="py-1">
                <button
                  onClick={() => {
                    setDropdownOpen(false);
                    logout();
                  }}
                  className="w-full text-left px-3.5 py-1.5 text-rose-600 hover:bg-rose-50 font-medium flex items-center space-x-2 transition-colors cursor-pointer"
                >
                  <LogOut className="w-3.5 h-3.5" />
                  <span>Sign Out</span>
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
