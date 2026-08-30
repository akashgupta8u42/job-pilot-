import React, { useState } from 'react';
import { ApplicationResponse, ApplicationStatus } from '../../types/application.js';
import { Calendar } from 'lucide-react';

export interface ApplicationCardProps {
  application: ApplicationResponse;
  onStatusChange: (id: string, newStatus: ApplicationStatus) => Promise<void>;
  onViewDetails: (app: ApplicationResponse) => void;
}

const ALL_STATUSES: ApplicationStatus[] = [
  'WISHLIST',
  'APPLIED',
  'SCREENING',
  'INTERVIEWING',
  'OFFER',
  'ACCEPTED',
  'REJECTED',
  'WITHDRAWN',
];

export const ApplicationCard: React.FC<ApplicationCardProps> = ({
  application,
  onStatusChange,
  onViewDetails,
}) => {
  const [isUpdating, setIsUpdating] = useState(false);

  const handleStatusSelect = async (e: React.ChangeEvent<HTMLSelectElement>) => {
    const targetStatus = e.target.value as ApplicationStatus;
    if (targetStatus === application.status || isUpdating) return;
    setIsUpdating(true);
    try {
      await onStatusChange(application.id, targetStatus);
    } finally {
      setIsUpdating(false);
    }
  };

  const initial = application.company ? application.company.charAt(0).toUpperCase() : 'C';

  return (
    <div
      onClick={() => onViewDetails(application)}
      className="p-3 rounded-lg bg-white border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] hover:border-zinc-300 hover:shadow-sm transition-all cursor-pointer select-none space-y-2 group"
    >
      <div className="flex items-start space-x-2.5 min-w-0">
        <div className="w-6 h-6 rounded-md bg-zinc-100 border border-zinc-200/70 text-zinc-700 flex items-center justify-center text-[11px] font-semibold shrink-0">
          {initial}
        </div>
        <div className="min-w-0 flex-1">
          <h4
            className="text-xs font-semibold text-zinc-900 leading-tight truncate hover:text-zinc-700 transition-colors"
            title={application.jobTitle}
          >
            {application.jobTitle}
          </h4>
          <p className="text-[11px] text-zinc-500 truncate mt-0.5 font-medium">
            {application.company}
          </p>
        </div>
      </div>

      {application.notes && (
        <p className="text-[11px] text-zinc-600 line-clamp-2 italic bg-zinc-50 p-1.5 rounded-md border border-zinc-100 leading-relaxed font-sans">
          &ldquo;{application.notes}&rdquo;
        </p>
      )}

      <div className="pt-2 border-t border-zinc-100 flex items-center justify-between gap-1.5 text-[11px]">
        <span className="text-[10px] text-zinc-400 font-mono flex items-center">
          <Calendar className="w-3 h-3 mr-1 text-zinc-400 shrink-0" />
          {application.appliedDate
            ? new Date(application.appliedDate).toLocaleDateString([], { month: 'short', day: 'numeric' })
            : 'Wishlist'}
        </span>

        {/* Quick status selector */}
        <div
          className="relative shrink-0"
          onClick={(e) => e.stopPropagation()} // Prevent card click
        >
          <select
            value={application.status}
            onChange={handleStatusSelect}
            disabled={isUpdating}
            className="text-[10px] font-medium rounded px-1.5 py-0.5 border border-zinc-200 bg-zinc-50 text-zinc-700 hover:bg-zinc-100 transition-colors cursor-pointer focus:outline-none focus:ring-1 focus:ring-zinc-900 font-mono"
          >
            {ALL_STATUSES.map((st) => (
              <option key={st} value={st}>
                {st}
              </option>
            ))}
          </select>
        </div>
      </div>
    </div>
  );
};
