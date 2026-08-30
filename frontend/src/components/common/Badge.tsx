import React from 'react';

export type BadgeVariant =
  | 'brand'
  | 'emerald'
  | 'amber'
  | 'rose'
  | 'slate'
  | 'sky'
  | 'purple'
  | 'teal'
  | 'indigo';

export interface BadgeProps extends React.HTMLAttributes<HTMLSpanElement> {
  variant?: BadgeVariant;
  size?: 'xs' | 'sm' | 'md';
  dot?: boolean;
}

export const Badge: React.FC<BadgeProps> = ({
  children,
  variant = 'brand',
  size = 'sm',
  dot = false,
  className = '',
  ...props
}) => {
  const sizeStyles = {
    xs: 'px-1.5 py-0.2 text-[10px] font-medium leading-tight',
    sm: 'px-2 py-0.5 text-[11px] font-medium leading-tight',
    md: 'px-2.5 py-1 text-xs font-semibold leading-tight',
  };

  const variantStyles: Record<BadgeVariant, { badge: string; dot: string }> = {
    brand: {
      badge: 'bg-zinc-900 text-white border-zinc-900',
      dot: 'bg-white',
    },
    emerald: {
      badge: 'bg-emerald-50 text-emerald-700 border-emerald-200/80',
      dot: 'bg-emerald-500',
    },
    amber: {
      badge: 'bg-amber-50 text-amber-800 border-amber-200/80',
      dot: 'bg-amber-500',
    },
    rose: {
      badge: 'bg-rose-50 text-rose-700 border-rose-200/80',
      dot: 'bg-rose-500',
    },
    slate: {
      badge: 'bg-zinc-100 text-zinc-700 border-zinc-200/80',
      dot: 'bg-zinc-500',
    },
    sky: {
      badge: 'bg-sky-50 text-sky-700 border-sky-200/80',
      dot: 'bg-sky-500',
    },
    purple: {
      badge: 'bg-purple-50 text-purple-700 border-purple-200/80',
      dot: 'bg-purple-500',
    },
    teal: {
      badge: 'bg-teal-50 text-teal-700 border-teal-200/80',
      dot: 'bg-teal-500',
    },
    indigo: {
      badge: 'bg-indigo-50 text-indigo-700 border-indigo-200/80',
      dot: 'bg-indigo-500',
    },
  };

  const activeVariant = variantStyles[variant] || variantStyles.slate;

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md border tracking-tight transition-colors ${sizeStyles[size]} ${activeVariant.badge} ${className}`}
      {...props}
    >
      {dot && <span className={`w-1.5 h-1.5 rounded-full shrink-0 ${activeVariant.dot}`} />}
      <span className="truncate">{children}</span>
    </span>
  );
};
