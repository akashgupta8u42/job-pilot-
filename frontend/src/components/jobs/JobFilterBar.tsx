import React from 'react';
import { Search, X } from 'lucide-react';

export interface JobFilterBarProps {
  searchQuery: string;
  onSearchChange: (q: string) => void;
  totalJobs: number;
}

export const JobFilterBar: React.FC<JobFilterBarProps> = ({
  searchQuery,
  onSearchChange,
  totalJobs,
}) => {
  return (
    <div className="flex flex-col sm:flex-row items-center justify-between gap-3 mb-5">
      <div className="relative w-full sm:w-80">
        <div className="absolute inset-y-0 left-0 pl-2.5 flex items-center pointer-events-none text-zinc-400">
          <Search className="w-3.5 h-3.5" />
        </div>
        <input
          type="text"
          placeholder="Search by job title, company, or skill..."
          value={searchQuery}
          onChange={(e) => onSearchChange(e.target.value)}
          className="block w-full pl-8 pr-7 py-1.5 text-xs rounded-md border border-zinc-200 bg-white text-zinc-900 placeholder:text-zinc-400 focus:border-zinc-900 focus:ring-2 focus:ring-zinc-900/10 focus:outline-none transition-all shadow-subtle font-normal"
        />
        {searchQuery && (
          <button
            onClick={() => onSearchChange('')}
            className="absolute inset-y-0 right-0 pr-2 flex items-center text-zinc-400 hover:text-zinc-700 cursor-pointer"
            aria-label="Clear search"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        )}
      </div>

      <div className="text-xs text-zinc-500 self-end sm:self-center font-normal">
        Showing <span className="font-semibold text-zinc-900 tabular-nums">{totalJobs}</span> target {totalJobs === 1 ? 'job' : 'jobs'}
      </div>
    </div>
  );
};
