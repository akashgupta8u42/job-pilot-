import React from 'react';
import { VelocityResponse } from '../../types/analytics.js';
import { TrendingUp, Clock } from 'lucide-react';

export interface VelocityChartProps {
  velocity: VelocityResponse;
  timeframe: 'weekly' | 'monthly';
  onTimeframeChange: (tf: 'weekly' | 'monthly') => void;
}

export const VelocityChart: React.FC<VelocityChartProps> = ({
  velocity,
  timeframe,
  onTimeframeChange,
}) => {
  const points = velocity.velocityPoints || [];
  const maxCount = Math.max(...points.map((p) => p.applicationCount), 1);

  return (
    <div className="space-y-4">
      {/* Header with Timeframe Switcher */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="flex items-center space-x-4">
          <div className="flex items-center text-xs text-zinc-600 font-medium">
            <TrendingUp className="w-3.5 h-3.5 text-zinc-700 mr-1.5 shrink-0" />
            <span>
              Total: <strong className="text-zinc-900 tabular-nums font-mono">{velocity.totalSubmitted}</strong> submitted
            </span>
          </div>
          <div className="flex items-center text-xs text-zinc-600 font-medium">
            <Clock className="w-3.5 h-3.5 text-zinc-500 mr-1.5 shrink-0" />
            <span>
              Avg Response:{' '}
              <strong className="text-zinc-900 tabular-nums font-mono">
                {velocity.averageResponseTimeDays.toFixed(1)} days
              </strong>
            </span>
          </div>
        </div>

        <div className="inline-flex rounded-md p-0.5 bg-zinc-100 border border-zinc-200 shadow-subtle self-start sm:self-auto">
          <button
            onClick={() => onTimeframeChange('weekly')}
            className={`px-2.5 py-1 text-xs font-medium rounded transition-all cursor-pointer ${
              timeframe === 'weekly'
                ? 'bg-white text-zinc-900 shadow-sm'
                : 'text-zinc-500 hover:text-zinc-800'
            }`}
          >
            Weekly (8 Wks)
          </button>
          <button
            onClick={() => onTimeframeChange('monthly')}
            className={`px-2.5 py-1 text-xs font-medium rounded transition-all cursor-pointer ${
              timeframe === 'monthly'
                ? 'bg-white text-zinc-900 shadow-sm'
                : 'text-zinc-500 hover:text-zinc-800'
            }`}
          >
            Monthly (6 Mos)
          </button>
        </div>
      </div>

      {/* Bar Chart Visualizer */}
      {points.length > 0 ? (
        <div className="pt-3">
          <div className="flex items-end justify-between gap-2 h-40 border-b border-zinc-200 px-2 pb-2">
            {points.map((pt) => {
              const heightPercent = Math.max((pt.applicationCount / maxCount) * 100, 6);
              return (
                <div key={pt.period} className="flex-1 flex flex-col items-center gap-1 group">
                  {/* Count Label */}
                  <span className="text-[11px] font-medium text-zinc-700 group-hover:text-zinc-900 transition-colors tabular-nums font-mono">
                    {pt.applicationCount}
                  </span>

                  {/* Vertical Bar */}
                  <div className="w-full max-w-[32px] bg-zinc-100 rounded-t-md overflow-hidden h-28 flex items-end">
                    <div
                      className={`w-full rounded-t-md transition-all duration-300 ${
                        pt.applicationCount > 0
                          ? 'bg-zinc-900 group-hover:bg-zinc-800 shadow-sm'
                          : 'bg-zinc-200'
                      }`}
                      style={{ height: `${heightPercent}%` }}
                    />
                  </div>

                  {/* Period Label */}
                  <span
                    className="text-[10px] font-mono text-zinc-400 truncate max-w-[55px] text-center"
                    title={`${pt.label} (${pt.startDate} to ${pt.endDate})`}
                  >
                    {pt.label}
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="py-10 text-center text-xs text-zinc-400 font-medium">
          No submission velocity records found for this timeframe.
        </div>
      )}
    </div>
  );
};
