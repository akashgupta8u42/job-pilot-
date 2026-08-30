import React from 'react';

export interface EmptyStateProps {
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
  secondaryAction?: React.ReactNode;
  className?: string;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  icon,
  title,
  description,
  action,
  secondaryAction,
  className = '',
}) => {
  return (
    <div
      className={`text-center py-14 px-6 sm:px-8 bg-white rounded-lg border border-dashed border-zinc-300 shadow-subtle flex flex-col items-center justify-center ${className}`}
    >
      <div className="w-11 h-11 rounded-lg bg-zinc-100 text-zinc-700 flex items-center justify-center mb-3.5 border border-zinc-200 shadow-subtle">
        {icon}
      </div>
      <h3 className="text-sm font-semibold text-zinc-900 tracking-tight">{title}</h3>
      <p className="mt-1 text-xs text-zinc-500 max-w-sm leading-relaxed font-normal">
        {description}
      </p>
      {(action || secondaryAction) && (
        <div className="mt-5 flex flex-wrap items-center justify-center gap-2.5">
          {action}
          {secondaryAction}
        </div>
      )}
    </div>
  );
};
