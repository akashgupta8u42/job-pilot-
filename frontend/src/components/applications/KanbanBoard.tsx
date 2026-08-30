import React from 'react';
import { ApplicationResponse, ApplicationStatus } from '../../types/application.js';
import { KanbanColumn } from './KanbanColumn.js';

export interface KanbanBoardProps {
  applications: ApplicationResponse[];
  onStatusChange: (id: string, newStatus: ApplicationStatus) => Promise<void>;
  onViewDetails: (app: ApplicationResponse) => void;
}

const KANBAN_COLUMNS: Array<{ status: ApplicationStatus; title: string }> = [
  { status: 'WISHLIST', title: 'Wishlist' },
  { status: 'APPLIED', title: 'Applied' },
  { status: 'SCREENING', title: 'Screening' },
  { status: 'INTERVIEWING', title: 'Interviewing' },
  { status: 'OFFER', title: 'Offer' },
  { status: 'ACCEPTED', title: 'Accepted' },
  { status: 'REJECTED', title: 'Rejected' },
];

export const KanbanBoard: React.FC<KanbanBoardProps> = ({
  applications,
  onStatusChange,
  onViewDetails,
}) => {
  return (
    <div className="flex gap-4 overflow-x-auto pb-6 pt-1 select-none">
      {KANBAN_COLUMNS.map((col) => {
        const columnApps = applications.filter((app) => app.status === col.status);
        return (
          <KanbanColumn
            key={col.status}
            status={col.status}
            title={col.title}
            applications={columnApps}
            onStatusChange={onStatusChange}
            onViewDetails={onViewDetails}
          />
        );
      })}
    </div>
  );
};
