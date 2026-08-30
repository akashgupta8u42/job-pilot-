import React from 'react';
import { JobResponse } from '../../types/job.js';
import { Modal, Badge, Button } from '../common/index.js';
import {
  Building2,
  MapPin,
  DollarSign,
  ExternalLink,
  Sparkles,
  CheckCircle2,
  ListChecks,
} from 'lucide-react';
import { parseSkills } from '../../utils/parsers.js';

export interface JobDetailModalProps {
  job: JobResponse | null;
  isOpen: boolean;
  onClose: () => void;
  onMatch: (job: JobResponse) => void;
  onApply: (job: JobResponse) => void;
  onOpenAiStudio?: (job: JobResponse) => void;
}

export const JobDetailModal: React.FC<JobDetailModalProps> = ({
  job,
  isOpen,
  onClose,
  onMatch,
  onApply,
  onOpenAiStudio,
}) => {
  if (!job) return null;

  const reqs = job.requirements;
  const parsedSkillsList = parseSkills(reqs?.requiredSkills || job.parsedSkills);

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={job.title}
      subtitle={`${job.company} • Added ${new Date(job.createdAt).toLocaleDateString()}`}
      maxWidth="2xl"
      footer={
        <div className="flex items-center justify-between w-full">
          <Button variant="outline" size="xs" onClick={onClose}>
            Close
          </Button>
          <div className="flex items-center space-x-2">
            {onOpenAiStudio && (
              <Button
                variant="outline"
                size="xs"
                onClick={() => onOpenAiStudio(job)}
                leftIcon={<Sparkles className="w-3.5 h-3.5 text-zinc-700" />}
              >
                AI Career Studio
              </Button>
            )}
            <Button
              variant="outline"
              size="xs"
              onClick={() => onMatch(job)}
              leftIcon={<Sparkles className="w-3.5 h-3.5 text-amber-500" />}
            >
              Analyze Match
            </Button>
            <Button variant="primary" size="xs" onClick={() => onApply(job)}>
              Track Application
            </Button>
          </div>
        </div>
      }
    >
      <div className="space-y-4 max-h-[70vh] overflow-y-auto pr-1">
        {/* Key Attributes Banner */}
        <div className="flex flex-wrap items-center gap-2.5 p-3 bg-zinc-50 rounded-lg border border-zinc-200/80 text-xs text-zinc-700">
          <div className="flex items-center font-semibold text-zinc-900">
            <Building2 className="w-3.5 h-3.5 mr-1 text-zinc-400" />
            {job.company}
          </div>
          {job.location && (
            <div className="flex items-center text-zinc-500">
              <MapPin className="w-3.5 h-3.5 mr-1 text-zinc-400" />
              {job.location}
            </div>
          )}
          {job.salaryRange && (
            <div className="flex items-center text-emerald-700 font-medium font-mono bg-emerald-50 px-1.5 py-0.2 rounded border border-emerald-200/60">
              <DollarSign className="w-3.5 h-3.5 mr-0.5 text-emerald-600" />
              {job.salaryRange}
            </div>
          )}
          {reqs?.experienceLevel && (
            <Badge variant="slate" size="xs">
              {reqs.experienceLevel}
            </Badge>
          )}
          {job.sourceUrl && (
            <a
              href={job.sourceUrl}
              target="_blank"
              rel="noreferrer"
              className="ml-auto text-zinc-600 hover:text-zinc-900 font-medium flex items-center"
            >
              Original Posting <ExternalLink className="w-3 h-3 ml-1" />
            </a>
          )}
        </div>

        {/* AI Extracted Skills Breakdown */}
        {reqs ? (
          <div className="space-y-3.5">
            {reqs.requiredSkills && reqs.requiredSkills.length > 0 && (
              <div>
                <h4 className="text-xs font-semibold uppercase tracking-wider text-zinc-700 mb-1.5 flex items-center">
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 mr-1.5" />
                  Required Core Skills ({reqs.requiredSkills.length})
                </h4>
                <div className="flex flex-wrap gap-1">
                  {reqs.requiredSkills.map((s, idx) => (
                    <span key={idx} className="bg-zinc-100 text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                      {s}
                    </span>
                  ))}
                </div>
              </div>
            )}

            {reqs.niceToHaveSkills && reqs.niceToHaveSkills.length > 0 && (
              <div>
                <h4 className="text-xs font-semibold uppercase tracking-wider text-zinc-700 mb-1.5">
                  Preferred / Nice-to-Have Skills
                </h4>
                <div className="flex flex-wrap gap-1">
                  {reqs.niceToHaveSkills.map((s, idx) => (
                    <span key={idx} className="bg-zinc-50 text-zinc-600 text-[11px] px-2 py-0.5 rounded border border-zinc-200/60 font-mono">
                      {s}
                    </span>
                  ))}
                </div>
              </div>
            )}

            {reqs.keyResponsibilities && reqs.keyResponsibilities.length > 0 && (
              <div>
                <h4 className="text-xs font-semibold uppercase tracking-wider text-zinc-700 mb-1.5 flex items-center">
                  <ListChecks className="w-3.5 h-3.5 text-zinc-400 mr-1.5" />
                  Key Responsibilities
                </h4>
                <ul className="space-y-1 text-xs text-zinc-600 font-sans">
                  {reqs.keyResponsibilities.map((resp, idx) => (
                    <li key={idx} className="flex items-start">
                      <span className="text-zinc-400 mr-1.5 font-bold">&bull;</span>
                      <span>{resp}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>
        ) : (
          parsedSkillsList.length > 0 && (
            <div>
              <h4 className="text-xs font-semibold uppercase tracking-wider text-zinc-700 mb-1.5 flex items-center">
                <Sparkles className="w-3.5 h-3.5 text-zinc-600 mr-1.5" />
                AI Extracted Required Skills ({parsedSkillsList.length})
              </h4>
              <div className="flex flex-wrap gap-1">
                {parsedSkillsList.map((s, idx) => (
                  <span key={idx} className="bg-zinc-100 text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                    {s}
                  </span>
                ))}
              </div>
            </div>
          )
        )}

        {/* Full Job Description */}
        <div>
          <h4 className="text-xs font-semibold uppercase tracking-wider text-zinc-700 mb-1.5">
            Job Description & Requirements
          </h4>
          <div className="p-3 bg-zinc-50 rounded-lg border border-zinc-200/80 text-xs text-zinc-700 whitespace-pre-wrap leading-relaxed max-h-60 overflow-y-auto font-sans">
            {job.rawDescription || 'No description provided.'}
          </div>
        </div>
      </div>
    </Modal>
  );
};
