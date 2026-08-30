import React from 'react';

export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'danger' | 'outline' | 'ghost' | 'brand-subtle';
  size?: 'xs' | 'sm' | 'md' | 'lg';
  isLoading?: boolean;
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
}

export const Button: React.FC<ButtonProps> = ({
  children,
  variant = 'primary',
  size = 'md',
  isLoading = false,
  leftIcon,
  rightIcon,
  className = '',
  disabled,
  ...props
}) => {
  const baseStyles =
    'inline-flex items-center justify-center font-medium rounded-md transition-all duration-150 active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-zinc-900/20 disabled:opacity-50 disabled:pointer-events-none disabled:active:scale-100 cursor-pointer select-none';

  const sizeStyles = {
    xs: 'px-2 py-1 text-xs gap-1 rounded-md font-medium',
    sm: 'px-3 py-1.5 text-xs gap-1.5 rounded-md font-medium',
    md: 'px-3.5 py-2 text-xs gap-2 rounded-md font-medium',
    lg: 'px-4 py-2 text-sm gap-2 rounded-md font-semibold',
  };

  const variantStyles = {
    primary:
      'bg-zinc-900 hover:bg-zinc-800 active:bg-black text-white shadow-sm border border-zinc-900',
    secondary:
      'border border-zinc-200 hover:border-zinc-300 bg-white hover:bg-zinc-50 active:bg-zinc-100 text-zinc-700 shadow-subtle',
    danger:
      'bg-rose-600 hover:bg-rose-700 active:bg-rose-800 text-white shadow-sm border border-rose-600',
    outline:
      'border border-zinc-200 hover:border-zinc-300 bg-white hover:bg-zinc-50 active:bg-zinc-100 text-zinc-700 shadow-subtle',
    ghost:
      'text-zinc-600 hover:text-zinc-900 hover:bg-zinc-100 active:bg-zinc-200/70 border border-transparent',
    'brand-subtle':
      'bg-zinc-100 hover:bg-zinc-200 text-zinc-900 border border-zinc-200/80',
  };

  return (
    <button
      className={`${baseStyles} ${sizeStyles[size]} ${variantStyles[variant]} ${className}`}
      disabled={disabled || isLoading}
      {...props}
    >
      {isLoading ? (
        <svg
          className="animate-spin -ml-0.5 mr-1.5 h-3.5 w-3.5 text-current shrink-0"
          fill="none"
          viewBox="0 0 24 24"
        >
          <circle
            className="opacity-25"
            cx="12"
            cy="12"
            r="10"
            stroke="currentColor"
            strokeWidth="4"
          />
          <path
            className="opacity-75"
            fill="currentColor"
            d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"
          />
        </svg>
      ) : (
        leftIcon && <span className="shrink-0">{leftIcon}</span>
      )}
      <span>{children}</span>
      {!isLoading && rightIcon && <span className="shrink-0">{rightIcon}</span>}
    </button>
  );
};
