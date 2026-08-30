import React from 'react';
import { SkillAnalyticsResponse } from '../../types/analytics.js';
import { Badge } from '../common/index.js';
import { CheckCircle2, Sparkles } from 'lucide-react';

export interface SkillDemandChartProps {
  skills: SkillAnalyticsResponse;
}

export const SkillDemandChart: React.FC<SkillDemandChartProps> = ({ skills }) => {
  if (!skills.topDemandedSkills || skills.topDemandedSkills.length === 0) {
    return (
      <div className="py-10 text-center text-xs text-zinc-400 font-normal leading-relaxed">
        No skill demand records available yet. Add target job postings to analyze market skill frequencies.
      </div>
    );
  }

  const maxPercentage = Math.max(...skills.topDemandedSkills.map((s) => s.demandPercentage), 100);

  return (
    <div className="space-y-3.5">
      {/* Overview Stat Counters */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 text-center text-xs">
        <div className="p-2.5 bg-zinc-50 rounded-md border border-zinc-200/80 shadow-subtle">
          <span className="text-[10px] uppercase font-mono text-zinc-400">Jobs Analyzed</span>
          <div className="text-base font-bold text-zinc-900 mt-0.5 tabular-nums">{skills.totalJobsAnalyzed}</div>
        </div>
        <div className="p-2.5 bg-zinc-50 rounded-md border border-zinc-200/80 shadow-subtle">
          <span className="text-[10px] uppercase font-mono text-zinc-400">Unique Skills</span>
          <div className="text-base font-bold text-zinc-900 mt-0.5 tabular-nums">{skills.totalUniqueSkills}</div>
        </div>
        <div className="p-2.5 bg-emerald-50/60 rounded-md border border-emerald-200/80 shadow-subtle">
          <span className="text-[10px] uppercase font-mono text-emerald-700">Covered</span>
          <div className="text-base font-bold text-emerald-800 mt-0.5 tabular-nums">{skills.matchedSkillsCount}</div>
        </div>
        <div className="p-2.5 bg-amber-50/60 rounded-md border border-amber-200/80 shadow-subtle">
          <span className="text-[10px] uppercase font-mono text-amber-700">Skill Gaps</span>
          <div className="text-base font-bold text-amber-800 mt-0.5 tabular-nums">{skills.missingSkillsCount}</div>
        </div>
      </div>

      {/* Progress Bars List */}
      <div className="space-y-2.5 pt-1">
        {skills.topDemandedSkills.map((item) => (
          <div key={item.skillName} className="space-y-1">
            <div className="flex items-center justify-between text-xs">
              <div className="flex items-center space-x-2 font-medium text-zinc-800 truncate pr-2">
                {item.inPrimaryResume ? (
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-500 shrink-0" />
                ) : (
                  <Sparkles className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                )}
                <span className="truncate">{item.skillName}</span>
                <span className="text-[10px] text-zinc-400 font-mono shrink-0">
                  ({item.jobCount} {item.jobCount === 1 ? 'job' : 'jobs'})
                </span>
              </div>

              <div className="flex items-center space-x-2 shrink-0">
                <span className="font-semibold text-zinc-700 tabular-nums text-xs font-mono">
                  {item.demandPercentage.toFixed(1)}%
                </span>
                <Badge variant={item.inPrimaryResume ? 'emerald' : 'amber'} size="xs">
                  {item.inPrimaryResume ? 'In Resume' : 'Skill Gap'}
                </Badge>
              </div>
            </div>

            {/* Horizontal Demand Bar */}
            <div className="w-full bg-zinc-100 h-1.5 rounded-full overflow-hidden">
              <div
                className={`h-full rounded-full transition-all duration-300 ${
                  item.inPrimaryResume ? 'bg-emerald-500' : 'bg-amber-400'
                }`}
                style={{ width: `${(item.demandPercentage / maxPercentage) * 100}%` }}
              />
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};
