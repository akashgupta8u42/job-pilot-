import React from 'react';
import { FunnelStatsResponse } from '../../types/analytics.js';

export interface FunnelVisualizerProps {
  funnel: FunnelStatsResponse;
}

export const FunnelVisualizer: React.FC<FunnelVisualizerProps> = ({ funnel }) => {
  const stages = [
    { name: 'Applied', count: funnel.appliedCount, rate: null, color: 'bg-zinc-700' },
    { name: 'Screening', count: funnel.screeningCount, rate: `${funnel.screeningRate.toFixed(1)}%`, color: 'bg-zinc-800' },
    { name: 'Interviewing', count: funnel.interviewingCount, rate: `${funnel.interviewRate.toFixed(1)}%`, color: 'bg-purple-600' },
    { name: 'Offer', count: funnel.offerCount, rate: `${funnel.offerRate.toFixed(1)}%`, color: 'bg-emerald-600' },
    { name: 'Accepted', count: funnel.acceptedCount, rate: `${funnel.acceptanceRate.toFixed(1)}%`, color: 'bg-teal-600' },
  ];

  const maxCount = Math.max(funnel.appliedCount, 1);

  return (
    <div className="space-y-4">
      {/* Funnel Flow Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-5 gap-2.5">
        {stages.map((st) => (
          <div
            key={st.name}
            className="p-3 bg-zinc-50 rounded-lg border border-zinc-200/80 flex flex-col justify-between relative shadow-subtle"
          >
            <div>
              <div className="flex items-center justify-between text-xs font-semibold text-zinc-500 uppercase tracking-wider">
                <span>{st.name}</span>
                {st.rate && (
                  <span className="text-[10px] font-mono font-medium text-zinc-700 bg-white px-1.5 py-0.2 rounded border border-zinc-200 tabular-nums">
                    {st.rate}
                  </span>
                )}
              </div>
              <div className="text-xl font-bold text-zinc-900 mt-1 tabular-nums">{st.count}</div>
            </div>

            {/* Visual Funnel Bar */}
            <div className="mt-2.5 w-full bg-zinc-200 h-1.5 rounded-full overflow-hidden">
              <div
                className={`h-full ${st.color} rounded-full transition-all duration-300`}
                style={{ width: `${Math.max((st.count / maxCount) * 100, 4)}%` }}
              />
            </div>
          </div>
        ))}
      </div>

      {/* Stage Breakdown Grid */}
      <div className="pt-3 border-t border-zinc-100">
        <h5 className="text-xs font-semibold uppercase tracking-wider text-zinc-500 mb-2.5">
          Current Pipeline Distribution
        </h5>
        <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-8 gap-2 text-center text-xs">
          {Object.entries(funnel.stageBreakdown).map(([st, count]) => (
            <div key={st} className="p-2 bg-white rounded-md border border-zinc-200/80 shadow-subtle">
              <div className="text-[10px] font-mono text-zinc-400 uppercase truncate">
                {st}
              </div>
              <div className="text-xs font-bold text-zinc-800 mt-0.5 tabular-nums">{count}</div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
