import React, { useState, useRef, useEffect } from 'react';
import { JobResponse } from '../../types/job.js';
import { Button } from '../common/index.js';
import {
  MapPin,
  DollarSign,
  Briefcase,
  Sparkles,
  Send,
  MoreVertical,
  Edit2,
  Trash2,
  Eye,
} from 'lucide-react';
import { parseSkills } from '../../utils/parsers.js';

export interface JobCardProps {
  job: JobResponse;
  onMatch: (job: JobResponse) => void;
  onApply: (job: JobResponse) => void;
  onEdit: (job: JobResponse) => void;
  onDelete: (id: string) => Promise<void>;
  onViewDetails: (job: JobResponse) => void;
}

export const JobCard: React.FC<JobCardProps> = ({
  job,
  onMatch,
  onApply,
  onEdit,
  onDelete,
  onViewDetails,
}) => {
  const [menuOpen, setMenuOpen] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const handleDelete = async () => {
    if (isDeleting) return;
    if (window.confirm(`Are you sure you want to delete "${job.title}" at ${job.company}?`)) {
      setIsDeleting(true);
      try {
        await onDelete(job.id);
      } finally {
        setIsDeleting(false);
      }
    }
  };

  const skills = parseSkills(job.requirements?.requiredSkills || job.parsedSkills);
  const expLevel = job.requirements?.experienceLevel;
  const companyInitial = job.company ? job.company.charAt(0).toUpperCase() : 'J';

  return (
    <div className="p-4 rounded-lg border border-zinc-200/80 bg-white shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 hover:shadow-sm transition-all duration-150 flex flex-col justify-between relative group">
      <div>
        {/* Top Row: Company Badge (28x28px) + Title + More Options */}
        <div className="flex items-start justify-between gap-2.5">
          <div className="flex items-start space-x-2.5 min-w-0 pr-1">
            <div className="w-7 h-7 rounded-md bg-zinc-900 text-white flex items-center justify-center font-semibold text-xs shrink-0 shadow-subtle">
              {companyInitial}
            </div>
            <div className="min-w-0">
              <h4
                onClick={() => onViewDetails(job)}
                className="text-xs font-semibold text-zinc-900 leading-tight truncate hover:text-zinc-700 cursor-pointer transition-colors"
                title={job.title}
              >
                {job.title}
              </h4>
              <p className="text-[11px] text-zinc-500 font-medium truncate mt-0.5">
                {job.company}
              </p>
            </div>
          </div>

          <div className="relative shrink-0" ref={menuRef}>
            <button
              onClick={() => setMenuOpen(!menuOpen)}
              className="p-1 rounded-md text-zinc-400 hover:text-zinc-700 hover:bg-zinc-100 transition-colors cursor-pointer"
              aria-label="Job actions"
            >
              <MoreVertical className="w-3.5 h-3.5" />
            </button>

            {menuOpen && (
              <div className="absolute right-0 mt-1 w-36 bg-white rounded-md shadow-modal border border-zinc-200 py-1 z-20 text-xs animate-slide-up">
                <button
                  onClick={() => {
                    setMenuOpen(false);
                    onViewDetails(job);
                  }}
                  className="w-full text-left px-3 py-1.5 hover:bg-zinc-50 flex items-center text-zinc-700 font-medium cursor-pointer"
                >
                  <Eye className="w-3.5 h-3.5 mr-2 text-zinc-400" />
                  View Details
                </button>
                <button
                  onClick={() => {
                    setMenuOpen(false);
                    onEdit(job);
                  }}
                  className="w-full text-left px-3 py-1.5 hover:bg-zinc-50 flex items-center text-zinc-700 font-medium cursor-pointer"
                >
                  <Edit2 className="w-3.5 h-3.5 mr-2 text-zinc-400" />
                  Edit Job
                </button>
                <button
                  onClick={() => {
                    setMenuOpen(false);
                    handleDelete();
                  }}
                  className="w-full text-left px-3 py-1.5 hover:bg-rose-50 flex items-center text-rose-600 font-medium cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5 mr-2" />
                  Delete Job
                </button>
              </div>
            )}
          </div>
        </div>

        {/* Metadata Row: Icons at 13px with text-xs text-zinc-500 */}
        <div className="mt-3 flex flex-wrap items-center gap-2 text-xs text-zinc-500">
          {expLevel && (
            <span className="inline-flex items-center text-[11px] text-zinc-600 bg-zinc-100 border border-zinc-200/60 px-1.5 py-0.2 rounded font-medium">
              <Briefcase className="w-3 h-3 mr-1 text-zinc-400 shrink-0" />
              {expLevel}
            </span>
          )}
          {job.location && (
            <span className="inline-flex items-center text-[11px] text-zinc-500">
              <MapPin className="w-3 h-3 mr-1 text-zinc-400 shrink-0" />
              <span className="truncate max-w-[110px]">{job.location}</span>
            </span>
          )}
          {job.salaryRange && (
            <span className="inline-flex items-center text-[11px] text-emerald-700 font-mono font-medium">
              <DollarSign className="w-3 h-3 mr-0.5 text-emerald-600 shrink-0" />
              {job.salaryRange}
            </span>
          )}
        </div>

        {/* Skill Badges */}
        {skills.length > 0 ? (
          <div className="mt-3 flex flex-wrap gap-1">
            {skills.slice(0, 4).map((skill, idx) => (
              <span
                key={idx}
                className="bg-zinc-100 text-zinc-700 text-[10px] px-1.5 py-0.5 rounded font-mono border border-zinc-200/60"
              >
                {skill}
              </span>
            ))}
            {skills.length > 4 && (
              <span className="text-[10px] text-zinc-500 font-mono self-center px-1">
                +{skills.length - 4}
              </span>
            )}
          </div>
        ) : (
          <p className="mt-2.5 text-[11px] text-zinc-400 italic">No specific skills extracted</p>
        )}
      </div>

      {/* Action Footer */}
      <div className="mt-4 pt-3 border-t border-zinc-100 flex items-center justify-between gap-2">
        <Button
          variant="outline"
          size="xs"
          onClick={() => onMatch(job)}
          leftIcon={<Sparkles className="w-3 h-3 text-amber-500" />}
          className="text-xs flex-1 font-medium"
        >
          Match Fit
        </Button>

        <Button
          variant="primary"
          size="xs"
          onClick={() => onApply(job)}
          leftIcon={<Send className="w-3 h-3" />}
          className="text-xs flex-1 font-medium"
        >
          Track App
        </Button>
      </div>
    </div>
  );
};
