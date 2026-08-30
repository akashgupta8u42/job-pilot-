import React from 'react';
import { ApplicationResponse, ApplicationStatus } from '../../types/application.js';
import { ApplicationCard } from './ApplicationCard.js';

export interface KanbanColumnProps {
  status: ApplicationStatus;
  title: string;
  applications: ApplicationResponse[];
  onStatusChange: (id: string, newStatus: ApplicationStatus) => Promise<void>;
  onViewDetails: (app: ApplicationResponse) => void;
}

const statusDotMap: Record<ApplicationStatus, string> = {
  WISHLIST: 'bg-zinc-400',
  APPLIED: 'bg-sky-500',
  SCREENING: 'bg-indigo-500',
  INTERVIEWING: 'bg-purple-500',
  OFFER: 'bg-emerald-500',
  ACCEPTED: 'bg-teal-500',
  REJECTED: 'bg-rose-500',
  WITHDRAWN: 'bg-zinc-400',
};

export const KanbanColumn: React.FC<KanbanColumnProps> = ({
  status,
  title,
  applications,
  onStatusChange,
  onViewDetails,
}) => {
  const dotColor = statusDotMap[status] || 'bg-zinc-400';

  return (
    <div className="flex flex-col w-72 shrink-0 bg-zinc-100/60 rounded-lg p-2.5 border border-zinc-200/80 min-h-[500px]">
      {/* Column Header */}
      <div className="flex items-center justify-between px-1 pb-2.5 mb-2 border-b border-zinc-200/70">
        <div className="flex items-center space-x-2">
          <span className={`w-2 h-2 rounded-full ${dotColor}`} />
          <h3 className="text-xs font-semibold text-zinc-800 tracking-tight">
            {title}
          </h3>
        </div>
        <span className="text-[11px] font-mono text-zinc-600 bg-white border border-zinc-200/80 px-2 py-0.2 rounded-full tabular-nums">
          {applications.length}
        </span>
      </div>

      {/* Cards Container */}
      <div className="flex-1 space-y-2 overflow-y-auto pr-0.5">
        {applications.length > 0 ? (
          applications.map((app) => (
            <ApplicationCard
              key={app.id}
              application={app}
              onStatusChange={onStatusChange}
              onViewDetails={onViewDetails}
            />
          ))
        ) : (
          <div className="h-28 flex items-center justify-center border border-dashed border-zinc-300 rounded-md text-[11px] text-zinc-400 font-medium bg-white/50">
            No applications
          </div>
        )}
      </div>
    </div>
  );
};
