import React, { useState } from 'react';
import { ResumeResponse } from '../../types/resume.js';
import { Card, Badge, Button } from '../common/index.js';
import { FileText, Star, RefreshCw, Download, Trash2, Eye, Sparkles, CheckCircle2 } from 'lucide-react';
import { resumeService } from '../../services/resumeService.js';
import { parseResumeData } from '../../utils/parsers.js';

export interface ResumeCardProps {
  resume: ResumeResponse;
  onSetPrimary: (id: string) => Promise<void>;
  onReanalyze: (id: string) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
  onViewDetails: (resume: ResumeResponse) => void;
}

export const ResumeCard: React.FC<ResumeCardProps> = ({
  resume,
  onSetPrimary,
  onReanalyze,
  onDelete,
  onViewDetails,
}) => {
  const [isSettingPrimary, setIsSettingPrimary] = useState(false);
  const [isReanalyzing, setIsReanalyzing] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);

  const handleSetPrimary = async () => {
    if (resume.isPrimary || isSettingPrimary) return;
    setIsSettingPrimary(true);
    try {
      await onSetPrimary(resume.id);
    } finally {
      setIsSettingPrimary(false);
    }
  };

  const handleReanalyze = async () => {
    if (isReanalyzing) return;
    setIsReanalyzing(true);
    try {
      await onReanalyze(resume.id);
    } finally {
      setIsReanalyzing(false);
    }
  };

  const handleDelete = async () => {
    if (isDeleting) return;
    if (window.confirm(`Are you sure you want to delete "${resume.fileName}"?`)) {
      setIsDeleting(true);
      try {
        await onDelete(resume.id);
      } finally {
        setIsDeleting(false);
      }
    }
  };

  const handleDownload = async () => {
    if (isDownloading) return;
    setIsDownloading(true);
    try {
      await resumeService.downloadResumeFile(resume.id, resume.fileName);
    } catch {
      alert('Failed to download resume file.');
    } finally {
      setIsDownloading(false);
    }
  };

  const parsed = parseResumeData(resume.parsedData);
  const skillsCount =
    (parsed?.skills?.languages?.length || 0) +
    (parsed?.skills?.frameworks?.length || 0) +
    (parsed?.skills?.databases?.length || 0) +
    (parsed?.skills?.toolsAndCloud?.length || 0);

  const fileFormat = resume.fileType.includes('pdf') ? 'PDF' : 'DOCX';

  return (
    <Card
      hoverable
      className={`flex flex-col justify-between group transition-all duration-200 ${
        resume.isPrimary ? 'ring-2 ring-emerald-500/30 border-emerald-300/80 bg-white' : 'bg-white'
      }`}
    >
      <div>
        {/* Header with Document Icon & Status */}
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start space-x-3 min-w-0 pr-1">
            <div className="p-2.5 rounded-xl bg-slate-900 text-white shadow-sm shrink-0 flex items-center justify-center">
              <FileText className="w-5 h-5 text-brand-300" />
            </div>
            <div className="min-w-0">
              <h4
                onClick={() => onViewDetails(resume)}
                className="text-sm font-bold text-slate-900 truncate hover:text-brand-600 cursor-pointer transition-colors"
                title={resume.fileName}
              >
                {resume.fileName}
              </h4>
              <p className="text-xs text-slate-500 mt-0.5 flex items-center gap-1.5 font-medium">
                <span className="font-semibold text-slate-700 bg-slate-100 px-1.5 py-0.2 rounded text-[10px]">
                  {fileFormat}
                </span>
                <span>&bull;</span>
                <span>{(resume.fileSize / 1024).toFixed(1)} KB</span>
              </p>
            </div>
          </div>

          <div className="shrink-0">
            {resume.isPrimary ? (
              <Badge variant="emerald" size="sm" dot>
                Primary Profile
              </Badge>
            ) : (
              <Button
                variant="ghost"
                size="xs"
                onClick={handleSetPrimary}
                disabled={isSettingPrimary}
                isLoading={isSettingPrimary}
                className="text-xs text-slate-400 hover:text-amber-500 p-1"
                title="Set as Primary Profile"
              >
                <Star className="w-4 h-4" />
              </Button>
            )}
          </div>
        </div>

        {/* AI Summary Preview Block */}
        {parsed?.summary ? (
          <div className="mt-3.5 p-3 rounded-xl bg-slate-50 border border-slate-200/80 text-xs text-slate-700 leading-relaxed line-clamp-2">
            {parsed.summary}
          </div>
        ) : (
          <div className="mt-3.5 p-3 rounded-xl bg-brand-50/50 border border-brand-100 text-xs text-brand-700 italic flex items-center gap-1.5">
            <Sparkles className="w-3.5 h-3.5 shrink-0 text-brand-600" />
            <span>AI profile extracted. Click &quot;View Analysis&quot; to inspect skills.</span>
          </div>
        )}

        {/* Skills count & quick inspection */}
        <div className="mt-3.5 flex items-center justify-between text-xs">
          <span className="font-bold text-slate-700 flex items-center gap-1.5">
            <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
            {skillsCount > 0 ? `${skillsCount} Extracted Competencies` : 'AI Skill Profile'}
          </span>
          <button
            onClick={() => onViewDetails(resume)}
            className="text-brand-600 hover:text-brand-700 font-bold inline-flex items-center text-xs transition-colors cursor-pointer"
          >
            <Eye className="w-3.5 h-3.5 mr-1" />
            View Analysis
          </button>
        </div>
      </div>

      {/* Footer Actions */}
      <div className="mt-4 pt-3.5 border-t border-slate-100 flex items-center justify-between text-xs">
        <span className="text-slate-400 text-[11px] font-medium">
          Uploaded {new Date(resume.createdAt).toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' })}
        </span>
        <div className="flex items-center space-x-1">
          <Button
            variant="ghost"
            size="xs"
            onClick={handleReanalyze}
            disabled={isReanalyzing}
            isLoading={isReanalyzing}
            className="p-1.5 text-slate-400 hover:text-slate-800"
            title="Re-run AI Analysis"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </Button>

          <Button
            variant="ghost"
            size="xs"
            onClick={handleDownload}
            disabled={isDownloading}
            isLoading={isDownloading}
            className="p-1.5 text-slate-400 hover:text-slate-800"
            title="Download Original Document"
          >
            <Download className="w-3.5 h-3.5" />
          </Button>

          <Button
            variant="ghost"
            size="xs"
            onClick={handleDelete}
            disabled={isDeleting}
            isLoading={isDeleting}
            className="p-1.5 text-slate-400 hover:text-rose-600"
            title="Delete Resume"
          >
            <Trash2 className="w-3.5 h-3.5" />
          </Button>
        </div>
      </div>
    </Card>
  );
};
