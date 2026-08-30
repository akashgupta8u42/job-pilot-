import React from 'react';

export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  title?: string;
  subtitle?: string;
  action?: React.ReactNode;
  footer?: React.ReactNode;
  padding?: 'none' | 'sm' | 'md' | 'lg';
  hoverable?: boolean;
}

export const Card: React.FC<CardProps> = ({
  title,
  subtitle,
  action,
  footer,
  padding = 'md',
  hoverable = false,
  children,
  className = '',
  ...props
}) => {
  const paddingStyles = {
    none: 'p-0',
    sm: 'p-3.5 sm:p-4',
    md: 'p-4 sm:p-5',
    lg: 'p-5 sm:p-6',
  };

  const hasHeader = title || subtitle || action;

  return (
    <div
      className={`bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] transition-all duration-150 ${
        hoverable ? 'hover:shadow-card-hover hover:border-zinc-300' : ''
      } ${className}`}
      {...props}
    >
      {hasHeader && (
        <div className="px-4 sm:px-5 py-3 border-b border-zinc-100 flex items-center justify-between gap-3">
          <div className="min-w-0">
            {title && <h3 className="text-sm font-semibold text-zinc-900 tracking-tight truncate">{title}</h3>}
            {subtitle && <p className="text-xs text-zinc-500 mt-0.5 leading-relaxed truncate">{subtitle}</p>}
          </div>
          {action && <div className="shrink-0 flex items-center">{action}</div>}
        </div>
      )}
      <div className={paddingStyles[padding]}>{children}</div>
      {footer && (
        <div className="px-4 sm:px-5 py-2.5 bg-zinc-50/60 border-t border-zinc-100 rounded-b-lg flex items-center justify-between">
          {footer}
        </div>
      )}
    </div>
  );
};
