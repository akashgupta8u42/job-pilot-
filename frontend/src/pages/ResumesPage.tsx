import React, { useEffect, useState, useCallback } from 'react';
import { resumeService } from '../services/resumeService.js';
import { ResumeResponse } from '../types/resume.js';
import { PageHeader } from '../components/layout/PageHeader.js';
import { Button, Alert, Badge, EmptyState } from '../components/common/index.js';
import { ResumeUploadModal } from '../components/resumes/index.js';
import {
  Plus,
  FileText,
  Sparkles,
  Download,
  Trash2,
  RefreshCw,
  Star,
  CheckCircle2,
  AlertTriangle,
  Code2,
  Layers,
  Database,
  Cloud,
  Copy,
  Check,
  Calendar,
} from 'lucide-react';
import { parseResumeData } from '../utils/parsers.js';
import { auditResumeContent } from '../utils/resumeAuditor.js';
import { aiGeneratorService, AiResumeAnalysisResponse } from '../services/aiGeneratorService.js';
import { AiStudioModal } from '../components/matching/AiStudioModal.js';

export const ResumesPage: React.FC = () => {
  const [resumes, setResumes] = useState<ResumeResponse[]>([]);
  const [selectedResumeId, setSelectedResumeId] = useState<string | null>(null);
  const [selectedResumeDetail, setSelectedResumeDetail] = useState<ResumeResponse | null>(null);
  const [aiAudit, setAiAudit] = useState<AiResumeAnalysisResponse | null>(null);
  const [isAiAuditing, setIsAiAuditing] = useState(false);
  const [auditSeed, setAuditSeed] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [isDetailLoading, setIsDetailLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [isUploadOpen, setIsUploadOpen] = useState(false);
  const [isAiStudioOpen, setIsAiStudioOpen] = useState(false);
  const [activeTab, setActiveTab] = useState<'intelligence' | 'rawText'>('intelligence');
  const [copied, setCopied] = useState(false);

  // Actions loading states
  const [isSettingPrimary, setIsSettingPrimary] = useState(false);
  const [isReanalyzing, setIsReanalyzing] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);

  const fetchResumes = useCallback(async () => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await resumeService.getResumes(0, 50);
      setResumes(data.content);
      if (data.content.length > 0) {
        const primary = data.content.find((r) => r.isPrimary) || data.content[0];
        setSelectedResumeId(primary.id);
      } else {
        setSelectedResumeId(null);
        setSelectedResumeDetail(null);
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to load resumes. Please try again later.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  const runAiAudit = useCallback(async (detail: ResumeResponse, seed: number = 0) => {
    setIsAiAuditing(true);
    try {
      const parsedData = parseResumeData(detail.parsedData);
      const res = await aiGeneratorService.generateAiResumeAnalysis({
        rawText: detail.rawText || '',
        fileName: detail.fileName,
        skills: parsedData?.skills,
        variationIndex: seed,
      });
      setAiAudit(res);
    } catch (err) {
      console.error('Failed to run AI audit', err);
    } finally {
      setIsAiAuditing(false);
    }
  }, []);

  const handleDeepAiReAudit = () => {
    if (!selectedResumeDetail || isAiAuditing) return;
    const nextSeed = auditSeed + 1;
    setAuditSeed(nextSeed);
    runAiAudit(selectedResumeDetail, nextSeed);
  };

  const loadResumeDetail = useCallback(async (id: string) => {
    setIsDetailLoading(true);
    try {
      const detail = await resumeService.getResume(id);
      setSelectedResumeDetail(detail);
      runAiAudit(detail);
    } catch {
      const fallback = resumes.find((r) => r.id === id) || null;
      setSelectedResumeDetail(fallback);
      if (fallback) runAiAudit(fallback);
    } finally {
      setIsDetailLoading(false);
    }
  }, [resumes, runAiAudit]);

  useEffect(() => {
    fetchResumes();
  }, [fetchResumes]);

  useEffect(() => {
    if (selectedResumeId) {
      loadResumeDetail(selectedResumeId);
    }
  }, [selectedResumeId, loadResumeDetail]);

  const handleSetPrimary = async (id: string) => {
    if (isSettingPrimary) return;
    setIsSettingPrimary(true);
    try {
      const updated = await resumeService.setPrimaryResume(id);
      setResumes((prev) =>
        prev.map((r) => ({
          ...r,
          isPrimary: r.id === updated.id,
        }))
      );
      if (selectedResumeDetail?.id === id) {
        setSelectedResumeDetail((prev) => (prev ? { ...prev, isPrimary: true } : null));
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to set primary resume.');
    } finally {
      setIsSettingPrimary(false);
    }
  };

  const handleReanalyze = async (id: string) => {
    if (isReanalyzing) return;
    setIsReanalyzing(true);
    try {
      const updated = await resumeService.reanalyzeResume(id);
      setResumes((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      if (selectedResumeDetail?.id === updated.id) {
        setSelectedResumeDetail(updated);
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to reanalyze resume.');
    } finally {
      setIsReanalyzing(false);
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Are you sure you want to delete this resume?')) return;
    try {
      await resumeService.deleteResume(id);
      const remaining = resumes.filter((r) => r.id !== id);
      setResumes(remaining);
      if (selectedResumeId === id) {
        const next = remaining.find((r) => r.isPrimary) || remaining[0];
        setSelectedResumeId(next ? next.id : null);
      }
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(axiosError.response?.data?.message || 'Failed to delete resume.');
    }
  };

  const handleDownload = async () => {
    if (!selectedResumeDetail || isDownloading) return;
    setIsDownloading(true);
    try {
      await resumeService.downloadResumeFile(
        selectedResumeDetail.id,
        selectedResumeDetail.fileName
      );
    } catch {
      setError('Failed to download resume file.');
    } finally {
      setIsDownloading(false);
    }
  };

  const handleCopyRawText = () => {
    if (selectedResumeDetail?.rawText) {
      navigator.clipboard.writeText(selectedResumeDetail.rawText);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    }
  };

  const parsed = selectedResumeDetail ? parseResumeData(selectedResumeDetail.parsedData) : null;
  const skills = parsed?.skills;
  const totalSkills =
    (skills?.languages?.length || 0) +
    (skills?.frameworks?.length || 0) +
    (skills?.databases?.length || 0) +
    (skills?.toolsAndCloud?.length || 0);

  return (
    <div className="space-y-6 animate-fade-in pb-8">
      <PageHeader
        title="Resume Intelligence Workspace"
        subtitle="Manage candidate documents, automated AI taxonomy classification, skill profiling, and primary profile selection"
        breadcrumbs={[{ label: 'Workspace', href: '/dashboard' }, { label: 'Resumes' }]}
        actions={
          <Button
            variant="primary"
            size="sm"
            onClick={() => setIsUploadOpen(true)}
            leftIcon={<Plus className="w-4 h-4" />}
          >
            Upload Resume
          </Button>
        }
      />

      {error && (
        <Alert variant="error" onClose={() => setError(null)}>
          {error}
        </Alert>
      )}

      {isLoading ? (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          <div className="lg:col-span-4 h-96 bg-white rounded-2xl border border-slate-200/80 animate-pulse" />
          <div className="lg:col-span-8 h-96 bg-white rounded-2xl border border-slate-200/80 animate-pulse" />
        </div>
      ) : resumes.length === 0 ? (
        <EmptyState
          icon={<FileText className="w-8 h-8 text-brand-600" />}
          title="Your resume workspace is empty"
          description="Upload your resume in PDF or DOCX format to trigger automated text extraction, AI skill taxonomy classification, and hybrid match fit scoring against target jobs."
          action={
            <Button
              variant="primary"
              size="sm"
              onClick={() => setIsUploadOpen(true)}
              leftIcon={<Plus className="w-4 h-4" />}
            >
              Upload Candidate Resume
            </Button>
          }
        />
      ) : (
        /* Master-Detail Document Workspace */
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Left Column: Document Index Navigator (4 Cols) */}
          <div className="lg:col-span-4 space-y-3">
            <div className="flex items-center justify-between px-1">
              <span className="text-[11px] font-mono font-bold uppercase tracking-wider text-slate-400">
                Uploaded Documents ({resumes.length})
              </span>
              <button
                onClick={() => setIsUploadOpen(true)}
                className="text-[11px] font-bold text-brand-600 hover:text-brand-700 flex items-center gap-1 cursor-pointer transition-colors"
              >
                <Plus className="w-3 h-3" /> Add New
              </button>
            </div>

            <div className="space-y-2.5">
              {resumes.map((resume) => {
                const isSelected = resume.id === selectedResumeId;
                const isPdf = resume.fileType.includes('pdf');
                return (
                  <div
                    key={resume.id}
                    onClick={() => setSelectedResumeId(resume.id)}
                    className={`
                      p-4 rounded-2xl border transition-all cursor-pointer select-none text-xs
                      ${
                        isSelected
                          ? 'bg-slate-900 text-white border-slate-800 shadow-md ring-1 ring-slate-800'
                          : 'bg-white text-slate-900 border-slate-200/90 hover:border-slate-300 hover:shadow-card'
                      }
                    `}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center space-x-2.5 min-w-0">
                        <div
                          className={`
                            w-7 h-7 rounded-md flex items-center justify-center font-mono text-[10px] font-semibold shrink-0
                            ${isSelected ? 'bg-zinc-800 text-zinc-300' : 'bg-zinc-100 text-zinc-600'}
                          `}
                        >
                          {isPdf ? 'PDF' : 'DOC'}
                        </div>
                        <div className="min-w-0">
                          <h4 className="font-semibold truncate text-xs" title={resume.fileName}>
                            {resume.fileName}
                          </h4>
                          <span
                            className={`text-[10px] font-mono block ${
                              isSelected ? 'text-zinc-400' : 'text-zinc-400'
                            }`}
                          >
                            {(resume.fileSize / 1024).toFixed(1)} KB &bull; {new Date(resume.createdAt).toLocaleDateString([], { month: 'short', day: 'numeric' })}
                          </span>
                        </div>
                      </div>

                      {resume.isPrimary && (
                        <span
                          className={`
                            text-[10px] font-mono px-1.5 py-0.2 rounded font-semibold uppercase shrink-0
                            ${
                              isSelected
                                ? 'bg-emerald-500/20 text-emerald-300 border border-emerald-500/30'
                                : 'bg-emerald-50 text-emerald-700 border border-emerald-200/80'
                            }
                          `}
                        >
                          Primary
                        </span>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Right Column: Selected Resume Live Dossier & AI Inspector (8 Cols) */}
          <div className="lg:col-span-8 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)] p-5 space-y-5">
            {isDetailLoading || !selectedResumeDetail ? (
              <div className="h-96 flex items-center justify-center animate-pulse">
                <span className="text-xs text-zinc-400 font-mono">Loading dossier intelligence...</span>
              </div>
            ) : (
              <>
                {/* Dossier Action Header */}
                <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-3.5 border-b border-zinc-100 gap-3">
                  <div>
                    <div className="flex items-center space-x-2 flex-wrap gap-y-1">
                      <h3 className="text-sm font-semibold text-zinc-900 truncate">
                        {selectedResumeDetail.fileName}
                      </h3>
                      {selectedResumeDetail.isPrimary ? (
                        <Badge variant="emerald" size="sm" dot>
                          Primary Profile
                        </Badge>
                      ) : (
                        <Button
                          variant="outline"
                          size="xs"
                          onClick={() => handleSetPrimary(selectedResumeDetail.id)}
                          isLoading={isSettingPrimary}
                          leftIcon={<Star className="w-3.5 h-3.5 text-amber-500" />}
                        >
                          Set as Primary
                        </Button>
                      )}
                    </div>
                    <p className="text-[11px] font-mono text-zinc-400 mt-1 flex items-center gap-2">
                      <Calendar className="w-3 h-3 text-zinc-400" />
                      Uploaded {new Date(selectedResumeDetail.createdAt).toLocaleDateString([], {
                        month: 'short',
                        day: 'numeric',
                        year: 'numeric',
                      })}{' '}
                      &bull; {(selectedResumeDetail.fileSize / 1024).toFixed(1)} KB
                    </p>
                  </div>

                  {/* Contextual Actions */}
                  <div className="flex items-center gap-1.5 shrink-0">
                    <Button
                      variant="outline"
                      size="xs"
                      onClick={() => setIsAiStudioOpen(true)}
                      leftIcon={<Sparkles className="w-3 h-3 text-zinc-700" />}
                    >
                      AI Studio
                    </Button>
                    <Button
                      variant="outline"
                      size="xs"
                      onClick={() => handleReanalyze(selectedResumeDetail.id)}
                      isLoading={isReanalyzing}
                      leftIcon={<RefreshCw className="w-3 h-3 text-zinc-500" />}
                      title="Re-run AI parser"
                    >
                      Re-Analyze
                    </Button>
                    <Button
                      variant="outline"
                      size="xs"
                      onClick={handleDownload}
                      isLoading={isDownloading}
                      leftIcon={<Download className="w-3 h-3 text-zinc-500" />}
                    >
                      Download
                    </Button>
                    <Button
                      variant="ghost"
                      size="xs"
                      onClick={() => handleDelete(selectedResumeDetail.id)}
                      className="text-rose-600 hover:bg-rose-50 hover:text-rose-700"
                      title="Delete resume"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                </div>

                {/* Dossier Tabs */}
                <div className="flex border-b border-zinc-100 text-xs font-semibold">
                  <button
                    onClick={() => setActiveTab('intelligence')}
                    className={`pb-2 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
                      activeTab === 'intelligence'
                        ? 'border-zinc-900 text-zinc-900 font-semibold'
                        : 'border-transparent text-zinc-500 hover:text-zinc-800'
                    }`}
                  >
                    <Sparkles className="w-3.5 h-3.5" />
                    AI Taxonomy & Profiling ({totalSkills})
                  </button>
                  <button
                    onClick={() => setActiveTab('rawText')}
                    className={`pb-2 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
                      activeTab === 'rawText'
                        ? 'border-zinc-900 text-zinc-900 font-semibold'
                        : 'border-transparent text-zinc-500 hover:text-zinc-800'
                    }`}
                  >
                    <FileText className="w-3.5 h-3.5" />
                    Extracted Plain Text
                  </button>
                </div>

                {activeTab === 'intelligence' ? (
                  <div className="space-y-4">
                    {/* Executive Summary Dossier Card */}
                    <div className="p-3.5 bg-zinc-50/80 rounded-lg border border-zinc-200/70 space-y-1">
                      <span className="text-[10px] font-mono uppercase tracking-wider text-zinc-400 block font-medium">
                        Executive Summary
                      </span>
                      <p className="text-xs text-zinc-700 leading-relaxed font-sans">
                        {parsed?.summary ||
                          'Structured summary parsed from document contents reflecting primary engineering competencies.'}
                      </p>
                    </div>

                    {/* ATS Readiness & Formatting Scorecard (Unified Light Theme) */}
                    {(() => {
                      const fallbackAudit = auditResumeContent(
                        selectedResumeDetail?.rawText || '',
                        parsed?.strengths,
                        parsed?.improvementAreas,
                        skills
                      );
                      const atsScore = aiAudit?.atsScore ?? fallbackAudit.atsScore;
                      const metricsRatio = aiAudit?.metricsRatio ?? fallbackAudit.metricsRatio;
                      const detectedVerbs = aiAudit?.detectedVerbs ?? fallbackAudit.detectedVerbs;
                      const strongVerbsCount = detectedVerbs.length;

                      return (
                        <div className="p-4 bg-zinc-50/90 rounded-lg border border-zinc-200/80 space-y-3">
                          <div className="flex items-center justify-between">
                            <span className="text-xs font-semibold uppercase tracking-wider text-zinc-800 flex items-center gap-1.5">
                              <Sparkles className="w-3.5 h-3.5 text-zinc-700" />
                              ATS Scanner Readiness Audit
                            </span>
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-bold font-mono text-zinc-900 tabular-nums">
                                {atsScore}% ATS HEALTH SCORE
                              </span>
                            </div>
                          </div>

                          {/* Refined Segmented Progress Bar */}
                          <div className="w-full h-2 bg-zinc-200 rounded-full overflow-hidden">
                            <div
                              className={`h-full transition-all duration-300 rounded-full ${
                                atsScore >= 80 ? 'bg-emerald-500' : atsScore >= 65 ? 'bg-zinc-900' : 'bg-amber-500'
                              }`}
                              style={{ width: `${atsScore}%` }}
                            />
                          </div>

                          <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5 text-xs pt-1">
                            <div className="p-2.5 bg-white rounded-md border border-zinc-200/80">
                              <span className="text-[10px] font-mono text-zinc-400 uppercase block">
                                Metrics Density
                              </span>
                              <span className="text-sm font-semibold text-zinc-900 tabular-nums">
                                {metricsRatio}%
                              </span>
                              <span className="text-[10px] text-zinc-500 block mt-0.5">
                                Quantifiable bullet points
                              </span>
                            </div>

                            <div className="p-2.5 bg-white rounded-md border border-zinc-200/80">
                              <span className="text-[10px] font-mono text-zinc-400 uppercase block">
                                Action Verbs
                              </span>
                              <span className="text-sm font-semibold text-zinc-900 tabular-nums">
                                {strongVerbsCount} detected
                              </span>
                              <span className="text-[10px] text-zinc-500 block mt-0.5 truncate font-sans">
                                {detectedVerbs.slice(0, 2).join(', ') || 'Leadership verbs'}
                              </span>
                            </div>

                            <div className="p-2.5 bg-white rounded-md border border-zinc-200/80">
                              <span className="text-[10px] font-mono text-zinc-400 uppercase block">
                                Skill Coverage
                              </span>
                              <span className="text-sm font-semibold text-zinc-900 tabular-nums">
                                {totalSkills} skills
                              </span>
                              <span className="text-[10px] text-zinc-500 block mt-0.5">
                                Across 4 taxonomies
                              </span>
                            </div>
                          </div>
                        </div>
                      );
                    })()}

                    {/* 4-Quadrant Skills Matrix */}
                    <div className="space-y-2.5">
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-semibold uppercase tracking-wider text-zinc-800">
                          Structured Skills Taxonomy
                        </span>
                        <span className="text-[11px] font-mono text-zinc-400">
                          {totalSkills} detected competencies
                        </span>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 text-xs">
                        {/* Languages */}
                        <div className="p-3 bg-zinc-50/70 rounded-lg border border-zinc-200/80">
                          <div className="flex items-center text-xs font-semibold text-zinc-800 mb-1.5">
                            <Code2 className="w-3.5 h-3.5 mr-1.5 text-zinc-700" />
                            Languages ({skills?.languages?.length || 0})
                          </div>
                          {skills?.languages && skills.languages.length > 0 ? (
                            <div className="flex flex-wrap gap-1">
                              {skills.languages.map((s, idx) => (
                                <span key={idx} className="bg-white text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                                  {s}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <span className="text-[11px] text-zinc-400 italic">None detected</span>
                          )}
                        </div>

                        {/* Frameworks */}
                        <div className="p-3 bg-zinc-50/70 rounded-lg border border-zinc-200/80">
                          <div className="flex items-center text-xs font-semibold text-zinc-800 mb-1.5">
                            <Layers className="w-3.5 h-3.5 mr-1.5 text-zinc-700" />
                            Frameworks & Libraries ({skills?.frameworks?.length || 0})
                          </div>
                          {skills?.frameworks && skills.frameworks.length > 0 ? (
                            <div className="flex flex-wrap gap-1">
                              {skills.frameworks.map((s, idx) => (
                                <span key={idx} className="bg-white text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                                  {s}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <span className="text-[11px] text-zinc-400 italic">None detected</span>
                          )}
                        </div>

                        {/* Databases */}
                        <div className="p-3 bg-zinc-50/70 rounded-lg border border-zinc-200/80">
                          <div className="flex items-center text-xs font-semibold text-zinc-800 mb-1.5">
                            <Database className="w-3.5 h-3.5 mr-1.5 text-zinc-700" />
                            Databases & Storage ({skills?.databases?.length || 0})
                          </div>
                          {skills?.databases && skills.databases.length > 0 ? (
                            <div className="flex flex-wrap gap-1">
                              {skills.databases.map((s, idx) => (
                                <span key={idx} className="bg-white text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                                  {s}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <span className="text-[11px] text-zinc-400 italic">None detected</span>
                          )}
                        </div>

                        {/* Tools & Cloud */}
                        <div className="p-3 bg-zinc-50/70 rounded-lg border border-zinc-200/80">
                          <div className="flex items-center text-xs font-semibold text-zinc-800 mb-1.5">
                            <Cloud className="w-3.5 h-3.5 mr-1.5 text-zinc-700" />
                            Cloud, DevOps & Tools ({skills?.toolsAndCloud?.length || 0})
                          </div>
                          {skills?.toolsAndCloud && skills.toolsAndCloud.length > 0 ? (
                            <div className="flex flex-wrap gap-1">
                              {skills.toolsAndCloud.map((s, idx) => (
                                <span key={idx} className="bg-white text-zinc-800 text-[11px] px-2 py-0.5 rounded border border-zinc-200/80 font-mono">
                                  {s}
                                </span>
                              ))}
                            </div>
                          ) : (
                            <span className="text-[11px] text-zinc-400 italic">None detected</span>
                          )}
                        </div>
                      </div>
                    </div>

                    {/* Side-by-Side Dynamic Strengths & Growth Areas Checklist Cards */}
                    {(() => {
                      const fallbackAudit = auditResumeContent(
                        selectedResumeDetail?.rawText || '',
                        parsed?.strengths,
                        parsed?.improvementAreas,
                        skills
                      );
                      const currentStrengths =
                        aiAudit?.strengths && aiAudit.strengths.length > 0
                          ? aiAudit.strengths
                          : fallbackAudit.dynamicStrengths;
                      const currentGrowth =
                        aiAudit?.growthAreas && aiAudit.growthAreas.length > 0
                          ? aiAudit.growthAreas
                          : fallbackAudit.dynamicGrowthAreas;

                      return (
                        <div className="space-y-2.5">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-semibold uppercase tracking-wider text-zinc-800 flex items-center gap-1.5">
                                <Sparkles className="w-3.5 h-3.5 text-zinc-700" />
                                AI Assessment
                              </span>
                              {aiAudit?.perspectiveLabel && (
                                <span className="text-[11px] font-medium bg-zinc-100 text-zinc-700 px-2 py-0.5 rounded border border-zinc-200/60 font-mono">
                                  {aiAudit.perspectiveLabel}
                                </span>
                              )}
                            </div>
                            <Button
                              variant="outline"
                              size="xs"
                              onClick={handleDeepAiReAudit}
                              isLoading={isAiAuditing}
                              disabled={isAiAuditing}
                              leftIcon={<Sparkles className="w-3 h-3 text-zinc-600" />}
                            >
                              Deep AI Re-Audit
                            </Button>
                          </div>

                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            {/* Strengths Checklist Card */}
                            <div className="p-3.5 bg-white rounded-lg border border-zinc-200/80 shadow-subtle space-y-2">
                              <h4 className="text-xs font-semibold text-zinc-900 flex items-center justify-between border-b border-zinc-100 pb-1.5">
                                <span className="flex items-center">
                                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 mr-1.5 shrink-0" />
                                  Personalized Strengths ({currentStrengths.length})
                                </span>
                                <span className="text-[10px] font-mono text-zinc-500">AI Tailored</span>
                              </h4>
                              <ul className="space-y-1.5 text-xs text-zinc-600 leading-relaxed font-sans">
                                {currentStrengths.map((st, idx) => (
                                  <li key={idx} className="flex items-start gap-1.5">
                                    <span className="text-emerald-600 font-bold leading-none mt-1">&bull;</span>
                                    <span>{st}</span>
                                  </li>
                                ))}
                              </ul>
                            </div>

                            {/* Growth / Improvement Areas Checklist Card */}
                            <div className="p-3.5 bg-white rounded-lg border border-zinc-200/80 shadow-subtle space-y-2">
                              <h4 className="text-xs font-semibold text-zinc-900 flex items-center justify-between border-b border-zinc-100 pb-1.5">
                                <span className="flex items-center">
                                  <AlertTriangle className="w-3.5 h-3.5 text-amber-500 mr-1.5 shrink-0" />
                                  Actionable Growth Areas ({currentGrowth.length})
                                </span>
                                <span className="text-[10px] font-mono text-zinc-500">Action Items</span>
                              </h4>
                              <ul className="space-y-1.5 text-xs text-zinc-600 leading-relaxed font-sans">
                                {currentGrowth.map((imp, idx) => (
                                  <li key={idx} className="flex items-start gap-1.5">
                                    <span className="text-amber-500 font-bold leading-none mt-1">&bull;</span>
                                    <span>{imp}</span>
                                  </li>
                                ))}
                              </ul>
                            </div>
                          </div>
                        </div>
                      );
                    })()}
                  </div>
                ) : (
                  /* Monospace Terminal View */
                  <div className="space-y-2.5">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-mono text-zinc-500">
                        Extracted plain text via Apache PDFBox / POI parser
                      </span>
                      <Button
                        variant="outline"
                        size="xs"
                        onClick={handleCopyRawText}
                        leftIcon={
                          copied ? (
                            <Check className="w-3 h-3 text-emerald-600" />
                          ) : (
                            <Copy className="w-3 h-3" />
                          )
                        }
                      >
                        {copied ? 'Copied' : 'Copy Text'}
                      </Button>
                    </div>

                    <div className="p-3.5 bg-zinc-950 text-zinc-300 rounded-lg font-mono text-xs max-h-96 overflow-y-auto whitespace-pre-wrap leading-relaxed border border-zinc-800 shadow-inner">
                      {selectedResumeDetail.rawText || 'No text extracted from this document.'}
                    </div>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      )}

      {/* Upload Modal */}
      <ResumeUploadModal
        isOpen={isUploadOpen}
        onClose={() => setIsUploadOpen(false)}
        onSuccess={(newResume) => {
          setResumes((prev) => [newResume, ...prev]);
          setSelectedResumeId(newResume.id);
        }}
      />

      {/* AI Career Studio Modal */}
      {selectedResumeDetail && (
        <AiStudioModal
          isOpen={isAiStudioOpen}
          onClose={() => setIsAiStudioOpen(false)}
          jobTitle="Target Engineering Role"
          companyName="Target Opportunity"
          matchedSkills={[
            ...(skills?.languages || []),
            ...(skills?.frameworks || []),
            ...(skills?.databases || []),
            ...(skills?.toolsAndCloud || []),
          ]}
          initialTab="bullets"
        />
      )}
    </div>
  );
};
