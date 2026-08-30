import React from 'react';
import { AlertCircle, CheckCircle, Info, XCircle, X } from 'lucide-react';

export type AlertVariant = 'info' | 'success' | 'warning' | 'error';

export interface AlertProps {
  variant?: AlertVariant;
  title?: string;
  children: React.ReactNode;
  onClose?: () => void;
  className?: string;
}

export const Alert: React.FC<AlertProps> = ({
  variant = 'info',
  title,
  children,
  onClose,
  className = '',
}) => {
  const variantStyles = {
    info: {
      container: 'bg-sky-50/80 border-sky-200 text-sky-900',
      icon: <Info className="w-4 h-4 text-sky-600 shrink-0 mt-0.5" />,
    },
    success: {
      container: 'bg-emerald-50/80 border-emerald-200 text-emerald-900',
      icon: <CheckCircle className="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />,
    },
    warning: {
      container: 'bg-amber-50/80 border-amber-200 text-amber-900',
      icon: <AlertCircle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />,
    },
    error: {
      container: 'bg-rose-50/80 border-rose-200 text-rose-900',
      icon: <XCircle className="w-4 h-4 text-rose-600 shrink-0 mt-0.5" />,
    },
  };

  const current = variantStyles[variant] || variantStyles.info;

  return (
    <div
      className={`rounded-lg border p-3.5 flex items-start space-x-3 text-xs leading-relaxed shadow-subtle animate-fade-in ${current.container} ${className}`}
      role="alert"
    >
      {current.icon}
      <div className="flex-1 min-w-0">
        {title && <h5 className="font-semibold text-xs mb-0.5 tracking-tight">{title}</h5>}
        <div className="leading-relaxed opacity-95">{children}</div>
      </div>
      {onClose && (
        <button
          onClick={onClose}
          className="text-zinc-400 hover:text-zinc-700 transition-colors p-0.5 rounded-md hover:bg-black/5 -mr-0.5 -mt-0.5 cursor-pointer"
          aria-label="Close alert"
        >
          <X className="w-3.5 h-3.5" />
        </button>
      )}
    </div>
  );
};
