import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  FileText,
  Briefcase,
  KanbanSquare,
  BarChart3,
  Sparkles,
  X,
  Compass,
} from 'lucide-react';

export interface SidebarProps {
  mobileOpen: boolean;
  onMobileClose: () => void;
}

const navItems = [
  { name: 'Dashboard', path: '/dashboard', icon: LayoutDashboard, badge: null, step: '01' },
  { name: 'Resumes', path: '/resumes', icon: FileText, badge: 'AI', step: '02' },
  { name: 'Target Jobs', path: '/jobs', icon: Briefcase, badge: null, step: '03' },
  { name: 'Applications', path: '/applications', icon: KanbanSquare, badge: null, step: '04' },
  { name: 'Analytics', path: '/analytics', icon: BarChart3, badge: null, step: '05' },
];

export const Sidebar: React.FC<SidebarProps> = ({ mobileOpen, onMobileClose }) => {
  const content = (
    <div className="flex flex-col h-full bg-zinc-950 text-zinc-300 w-60 border-r border-zinc-800/80 select-none">
      {/* Brand Header */}
      <div className="flex items-center justify-between h-14 px-4 border-b border-zinc-800/80 shrink-0">
        <div className="flex items-center space-x-2.5">
          <div className="w-7 h-7 rounded-md bg-zinc-100 text-zinc-900 flex items-center justify-center font-bold text-xs shadow-sm">
            <Sparkles className="w-3.5 h-3.5 fill-zinc-900 text-zinc-900" />
          </div>
          <div>
            <span className="text-xs font-semibold text-white tracking-tight flex items-center gap-1.5 leading-none">
              JobPilot
            </span>
            <span className="text-[10px] uppercase tracking-wider block font-medium text-zinc-400 mt-0.5">
              AI Placement
            </span>
          </div>
        </div>
        <button
          onClick={onMobileClose}
          className="lg:hidden text-zinc-400 hover:text-white p-1 rounded-md hover:bg-zinc-800 transition-colors"
          aria-label="Close sidebar"
        >
          <X className="w-4 h-4" />
        </button>
      </div>

      {/* Navigation Pipeline */}
      <div className="flex-1 py-4 px-2.5 space-y-1 overflow-y-auto">
        <div className="px-2.5 pb-2 text-[10px] font-mono uppercase tracking-wider text-zinc-500 flex items-center justify-between">
          <span className="flex items-center gap-1.5 font-medium">
            <Compass className="w-3 h-3 text-zinc-500" />
            Workflow Engine
          </span>
          <span className="text-[9px] text-zinc-600">01-05</span>
        </div>

        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.path}
              to={item.path}
              onClick={onMobileClose}
              className={({ isActive }) => `
                flex items-center justify-between px-2.5 py-1.5 rounded-md text-xs font-medium transition-all duration-150 group
                ${
                  isActive
                    ? 'bg-zinc-800/80 text-white shadow-sm border border-zinc-700/60'
                    : 'text-zinc-400 hover:bg-zinc-900 hover:text-zinc-100 border border-transparent'
                }
              `}
            >
              <div className="flex items-center space-x-2.5 min-w-0">
                <Icon className="w-4 h-4 shrink-0 transition-transform group-hover:scale-105 text-zinc-400 group-hover:text-white" />
                <span className="truncate">{item.name}</span>
              </div>
              <div className="flex items-center space-x-1.5 shrink-0">
                {item.badge && (
                  <span className="text-[9px] font-semibold uppercase tracking-wider bg-zinc-800 text-zinc-300 px-1.5 py-0.2 rounded border border-zinc-700">
                    {item.badge}
                  </span>
                )}
                <span className="text-[9px] font-mono text-zinc-600 group-hover:text-zinc-400">
                  {item.step}
                </span>
              </div>
            </NavLink>
          );
        })}
      </div>

      {/* Workspace Footer */}
      <div className="p-3 mx-2.5 mb-3 bg-zinc-900/60 rounded-md border border-zinc-800 text-[11px] space-y-1.5">
        <div className="flex items-center justify-between text-zinc-300 font-medium">
          <span className="text-xs font-semibold text-zinc-200">
            Placement OS
          </span>
          <span className="text-[10px] font-mono text-emerald-400 flex items-center gap-1 font-medium">
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse" />
            Active
          </span>
        </div>
        <p className="text-[10px] text-zinc-400 leading-relaxed font-sans">
          Deterministic skill matching and real-time application tracking.
        </p>
      </div>
    </div>
  );

  return (
    <>
      {/* Desktop static sidebar */}
      <div className="hidden lg:flex lg:shrink-0">{content}</div>

      {/* Mobile drawer overlay */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 lg:hidden animate-fade-in">
          <div
            className="fixed inset-0 bg-zinc-950/75 backdrop-blur-sm transition-opacity"
            onClick={onMobileClose}
          />
          <div className="fixed inset-y-0 left-0 z-50 flex animate-slide-up">{content}</div>
        </div>
      )}
    </>
  );
};
