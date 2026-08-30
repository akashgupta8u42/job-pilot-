import React from 'react';

export interface StatCardProps {
  title: string;
  value: string | number;
  subtitle?: string;
  icon: React.ReactNode;
  iconBgColor?: string;
  iconColor?: string;
  trend?: string;
  trendPositive?: boolean;
  className?: string;
}

export const StatCard: React.FC<StatCardProps> = ({
  title,
  value,
  subtitle,
  icon,
  iconBgColor = 'bg-brand-50',
  iconColor = 'text-brand-600',
  trend,
  trendPositive,
  className = '',
}) => {
  return (
    <div
      className={`p-5 bg-white rounded-xl border border-slate-200/80 shadow-card hover:shadow-card-hover transition-all duration-200 flex flex-col justify-between ${className}`}
    >
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 truncate">
          {title}
        </span>
        <div
          className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 border border-black/5 ${iconBgColor} ${iconColor}`}
        >
          {icon}
        </div>
      </div>

      <div className="mt-3">
        <div className="text-2xl font-black text-slate-900 tracking-tight tabular-nums">
          {value}
        </div>
        <div className="mt-1 flex items-center justify-between text-xs text-slate-500">
          {subtitle && <span className="truncate">{subtitle}</span>}
          {trend && (
            <span
              className={`font-semibold shrink-0 ml-2 ${
                trendPositive ? 'text-emerald-600' : 'text-slate-500'
              }`}
            >
              {trend}
            </span>
          )}
        </div>
      </div>
    </div>
  );
};
