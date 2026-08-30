import React, { useEffect } from 'react';
import { X } from 'lucide-react';

export interface ModalProps {
  isOpen: boolean;
  onClose: () => void;
  title?: string;
  subtitle?: string;
  children: React.ReactNode;
  footer?: React.ReactNode;
  maxWidth?: 'sm' | 'md' | 'lg' | 'xl' | '2xl' | '3xl';
}

export const Modal: React.FC<ModalProps> = ({
  isOpen,
  onClose,
  title,
  subtitle,
  children,
  footer,
  maxWidth = 'md',
}) => {
  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && isOpen) {
        onClose();
      }
    };
    if (isOpen) {
      document.body.style.overflow = 'hidden';
      window.addEventListener('keydown', handleKeyDown);
    }
    return () => {
      document.body.style.overflow = '';
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  const maxWidthStyles = {
    sm: 'max-w-sm',
    md: 'max-w-md',
    lg: 'max-w-lg',
    xl: 'max-w-xl',
    '2xl': 'max-w-2xl',
    '3xl': 'max-w-3xl',
  };

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto" role="dialog" aria-modal="true">
      <div className="flex min-h-full items-center justify-center p-4 text-center">
        {/* Backdrop */}
        <div
          className="fixed inset-0 bg-zinc-950/60 backdrop-blur-sm transition-opacity duration-150"
          onClick={onClose}
          aria-hidden="true"
        />

        {/* Modal Panel */}
        <div
          className={`w-full ${maxWidthStyles[maxWidth]} transform overflow-hidden rounded-lg bg-white text-left align-middle shadow-modal transition-all duration-150 z-10 border border-zinc-200/90 animate-slide-up flex flex-col max-h-[90vh]`}
        >
          {(title || subtitle) && (
            <div className="flex items-center justify-between border-b border-zinc-100 px-5 py-3.5 bg-white shrink-0">
              <div className="min-w-0 pr-3">
                {title && <h3 className="text-sm font-semibold text-zinc-900 tracking-tight truncate">{title}</h3>}
                {subtitle && <p className="text-xs text-zinc-500 mt-0.5 truncate leading-relaxed">{subtitle}</p>}
              </div>
              <button
                onClick={onClose}
                className="rounded-md p-1 text-zinc-400 hover:bg-zinc-100 hover:text-zinc-700 transition-colors shrink-0 cursor-pointer"
                aria-label="Close modal"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
          )}

          <div className="p-5 overflow-y-auto flex-1">{children}</div>

          {footer && (
            <div className="flex items-center justify-end space-x-2.5 border-t border-zinc-100 bg-zinc-50/60 px-5 py-3 shrink-0 rounded-b-lg">
              {footer}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
