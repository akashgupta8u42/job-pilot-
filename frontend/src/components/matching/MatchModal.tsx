import React, { useState, useEffect, useCallback } from 'react';
import { JobResponse } from '../../types/job.js';
import { ResumeResponse } from '../../types/resume.js';
import { MatchResponse } from '../../types/match.js';
import { resumeService } from '../../services/resumeService.js';
import { Modal, Badge, Button, Spinner, Alert } from '../common/index.js';
import { CheckCircle2, AlertCircle, Lightbulb, Send, Copy, Check, Sparkles } from 'lucide-react';
import { AiStudioModal } from './AiStudioModal.js';

export interface MatchModalProps {
  job: JobResponse | null;
  resumes: ResumeResponse[];
  isOpen: boolean;
  onClose: () => void;
  onApply: (job: JobResponse, resumeId?: string) => void;
}

export const MatchModal: React.FC<MatchModalProps> = ({
  job,
  resumes,
  isOpen,
  onClose,
  onApply,
}) => {
  const [selectedResumeId, setSelectedResumeId] = useState<string>('');
  const [matchResult, setMatchResult] = useState<MatchResponse | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copiedSuggestions, setCopiedSuggestions] = useState(false);
  const [isAiStudioOpen, setIsAiStudioOpen] = useState(false);

  const calculateMatch = useCallback(async (rId: string, jId: string) => {
    setIsLoading(true);
    setError(null);
    try {
      const match = await resumeService.matchWithJob(rId, jId);
      setMatchResult(match);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message ||
          'Failed to compute AI hybrid match score. Please ensure the resume has extracted text.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isOpen && job) {
      const primary = resumes.find((r) => r.isPrimary) || resumes[0];
      if (primary) {
        setSelectedResumeId(primary.id);
        calculateMatch(primary.id, job.id);
      } else {
        setError('No candidate resume found. Please upload a primary resume to calculate match scores.');
      }
    } else {
      setMatchResult(null);
      setError(null);
    }
  }, [isOpen, job, resumes, calculateMatch]);

  const handleResumeChange = (newResumeId: string) => {
    setSelectedResumeId(newResumeId);
    if (job && newResumeId) {
      calculateMatch(newResumeId, job.id);
    }
  };

  const handleCopySuggestions = () => {
    if (matchResult?.suggestions && matchResult.suggestions.length > 0) {
      navigator.clipboard.writeText(matchResult.suggestions.map((s) => `• ${s}`).join('\n'));
      setCopiedSuggestions(true);
      setTimeout(() => setCopiedSuggestions(false), 2000);
    }
  };

  if (!job) return null;

  const score = matchResult?.matchScore ?? 0;

  const getScoreTheme = (sc: number) => {
    if (sc >= 85) return { label: 'EXCELLENT FIT', badge: 'emerald' as const };
    if (sc >= 70) return { label: 'STRONG MATCH', badge: 'brand' as const };
    if (sc >= 50) return { label: 'MODERATE FIT', badge: 'amber' as const };
    return { label: 'SKILL GAP DETECTED', badge: 'rose' as const };
  };

  const currentTheme = getScoreTheme(score);

  return (
    <>
      <Modal
        isOpen={isOpen}
        onClose={onClose}
        title="Placement Intelligence Report"
        subtitle={`${job.title} at ${job.company}`}
        maxWidth="2xl"
        footer={
          <div className="flex flex-wrap items-center justify-between w-full gap-2">
            <Button
              variant="outline"
              size="xs"
              onClick={() => setIsAiStudioOpen(true)}
              leftIcon={<Sparkles className="w-3.5 h-3.5 text-zinc-700" />}
            >
              AI Career Studio (Cover Letter & STAR Bullets)
            </Button>
            <div className="flex items-center space-x-2">
              <Button variant="secondary" size="xs" onClick={onClose}>
                Close
              </Button>
              <Button
                variant="primary"
                size="xs"
                onClick={() => onApply(job, selectedResumeId)}
                leftIcon={<Send className="w-3.5 h-3.5" />}
              >
                Apply with this Resume
              </Button>
            </div>
          </div>
        }
      >
        <div className="space-y-4">
          {/* Evaluating Resume Selector */}
          {resumes.length > 1 && (
            <div className="flex flex-col sm:flex-row sm:items-center justify-between p-3 bg-zinc-50 rounded-lg border border-zinc-200/80 text-xs gap-2">
              <span className="font-medium text-zinc-700 flex items-center gap-1.5">
                <Sparkles className="w-3.5 h-3.5 text-zinc-600" />
                Evaluating Candidate Profile:
              </span>
              <select
                value={selectedResumeId}
                onChange={(e) => handleResumeChange(e.target.value)}
                className="bg-white border border-zinc-300 rounded-md px-2.5 py-1 text-zinc-900 focus:outline-none focus:ring-1 focus:ring-zinc-900 font-medium cursor-pointer shadow-subtle text-xs"
              >
                {resumes.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.fileName} {r.isPrimary ? '(Primary Profile)' : ''}
                  </option>
                ))}
              </select>
            </div>
          )}

          {error && (
            <Alert variant="error" onClose={() => setError(null)}>
              {error}
            </Alert>
          )}

          {isLoading ? (
            <div className="py-14 flex flex-col items-center justify-center">
              <Spinner size="lg" />
              <p className="mt-2.5 text-xs text-zinc-500 font-mono">
                Running hybrid skill overlap (50%), semantic AI alignment (35%), and seniority leveling (15%)...
              </p>
            </div>
          ) : matchResult ? (
            <div className="space-y-4">
              {/* Intelligence Report Header Block */}
              <div className="p-5 bg-zinc-950 text-white rounded-lg border border-zinc-800 shadow-card flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
                <div className="space-y-1.5 max-w-sm">
                  <div className="flex items-center gap-2">
                    <Badge variant={currentTheme.badge} size="md">
                      {currentTheme.label}
                    </Badge>
                    <span className="text-[10px] font-mono text-zinc-400">HYBRID FIT INDEX</span>
                  </div>
                  <h4 className="text-sm font-semibold text-zinc-100">
                    Role Compatibility Analysis
                  </h4>
                  <p className="text-xs text-zinc-400 leading-relaxed font-sans">
                    Deterministic keyword overlap (50%), context similarity (35%), and seniority alignment (15%).
                  </p>
                </div>

                {/* Large Score Metric */}
                <div className="flex items-baseline gap-2 shrink-0 self-center md:self-auto bg-zinc-900 px-5 py-3 rounded-lg border border-zinc-800">
                  <span className="text-4xl font-bold text-white tabular-nums tracking-tight">
                    {score}%
                  </span>
                  <span className="text-[10px] font-mono text-zinc-400 uppercase font-medium">
                    Score
                  </span>
                </div>
              </div>

              {/* Matched Capabilities vs Skill Gaps Matrix */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {/* Matched Skills */}
                <div className="p-3.5 bg-emerald-50/50 rounded-lg border border-emerald-200/80 space-y-2">
                  <h5 className="text-xs font-semibold uppercase tracking-wider text-emerald-900 flex items-center">
                    <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 mr-1.5" />
                    Matched Skills ({matchResult.matchedSkills.length})
                  </h5>
                  {matchResult.matchedSkills.length > 0 ? (
                    <div className="flex flex-wrap gap-1">
                      {matchResult.matchedSkills.map((s, idx) => (
                        <Badge key={idx} variant="emerald" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <p className="text-xs text-emerald-800/70 italic">No exact skill overlaps detected.</p>
                  )}
                </div>

                {/* Missing Skills */}
                <div className="p-3.5 bg-amber-50/50 rounded-lg border border-amber-200/80 space-y-2">
                  <h5 className="text-xs font-semibold uppercase tracking-wider text-amber-900 flex items-center">
                    <AlertCircle className="w-3.5 h-3.5 text-amber-600 mr-1.5" />
                    Missing Skills ({matchResult.missingSkills.length})
                  </h5>
                  {matchResult.missingSkills.length > 0 ? (
                    <div className="flex flex-wrap gap-1">
                      {matchResult.missingSkills.map((s, idx) => (
                        <Badge key={idx} variant="amber" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <p className="text-xs text-emerald-700 font-medium">All core job requirements met!</p>
                  )}
                </div>
              </div>

              {/* AI Resume Tailoring Strategy */}
              {matchResult.suggestions && matchResult.suggestions.length > 0 && (
                <div className="p-4 bg-zinc-50/80 rounded-lg border border-zinc-200/80 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <h5 className="text-xs font-semibold uppercase tracking-wider text-zinc-800 flex items-center">
                      <Lightbulb className="w-3.5 h-3.5 text-amber-500 mr-1.5" />
                      Actionable Resume Tailoring Suggestions
                    </h5>
                    <button
                      onClick={handleCopySuggestions}
                      className="text-[11px] font-medium text-zinc-600 hover:text-zinc-900 flex items-center gap-1 cursor-pointer transition-colors"
                    >
                      {copiedSuggestions ? (
                        <>
                          <Check className="w-3 h-3 text-emerald-600" />
                          <span className="text-emerald-600">Copied</span>
                        </>
                      ) : (
                        <>
                          <Copy className="w-3 h-3" />
                          <span>Copy All</span>
                        </>
                      )}
                    </button>
                  </div>

                  <ul className="space-y-1.5 text-xs text-zinc-700 leading-relaxed font-normal">
                    {matchResult.suggestions.map((sug, idx) => (
                      <li key={idx} className="flex items-start">
                        <span className="text-zinc-400 font-bold mr-1.5">&bull;</span>
                        <span>{sug}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          ) : null}
        </div>
      </Modal>

      {/* AI Career Studio Modal */}
      {job && (
        <AiStudioModal
          isOpen={isAiStudioOpen}
          onClose={() => setIsAiStudioOpen(false)}
          jobTitle={job.title}
          companyName={job.company}
          jobDescription={job.rawDescription}
          matchedSkills={matchResult?.matchedSkills || []}
          missingSkills={matchResult?.missingSkills || []}
        />
      )}
    </>
  );
};
