import React, { useState } from 'react';
import { ResumeResponse } from '../../types/resume.js';
import { Modal, Badge, Button } from '../common/index.js';
import {
  FileText,
  Download,
  CheckCircle2,
  AlertTriangle,
  Sparkles,
  Copy,
  Check,
  Code2,
  Layers,
  Database,
  Cloud,
  Star,
} from 'lucide-react';
import { resumeService } from '../../services/resumeService.js';
import { parseResumeData } from '../../utils/parsers.js';

export interface ResumeDetailModalProps {
  resume: ResumeResponse | null;
  isOpen: boolean;
  onClose: () => void;
  onSetPrimary?: (id: string) => Promise<void>;
}

export const ResumeDetailModal: React.FC<ResumeDetailModalProps> = ({
  resume,
  isOpen,
  onClose,
  onSetPrimary,
}) => {
  const [activeTab, setActiveTab] = useState<'analysis' | 'rawText'>('analysis');
  const [copied, setCopied] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);
  const [isSettingPrimary, setIsSettingPrimary] = useState(false);

  if (!resume) return null;

  const parsed = parseResumeData(resume.parsedData);
  const skills = parsed?.skills;

  const handleCopyRawText = () => {
    if (resume.rawText) {
      navigator.clipboard.writeText(resume.rawText);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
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

  const handleSetPrimary = async () => {
    if (!onSetPrimary || isSettingPrimary || resume.isPrimary) return;
    setIsSettingPrimary(true);
    try {
      await onSetPrimary(resume.id);
    } finally {
      setIsSettingPrimary(false);
    }
  };

  const totalSkills =
    (skills?.languages?.length || 0) +
    (skills?.frameworks?.length || 0) +
    (skills?.databases?.length || 0) +
    (skills?.toolsAndCloud?.length || 0);

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={resume.fileName}
      subtitle={`Uploaded on ${new Date(resume.createdAt).toLocaleDateString()} • ${(resume.fileSize / 1024).toFixed(1)} KB • ${resume.fileType.includes('pdf') ? 'PDF' : 'DOCX'}`}
      maxWidth="2xl"
      footer={
        <div className="flex items-center justify-between w-full">
          <div className="flex items-center space-x-2">
            {resume.isPrimary ? (
              <Badge variant="emerald" size="md" dot>
                Primary Candidate Profile
              </Badge>
            ) : onSetPrimary ? (
              <Button
                variant="outline"
                size="sm"
                onClick={handleSetPrimary}
                isLoading={isSettingPrimary}
                leftIcon={<Star className="w-3.5 h-3.5 text-amber-500" />}
              >
                Set as Primary
              </Button>
            ) : null}
          </div>
          <div className="flex items-center space-x-2">
            <Button
              variant="outline"
              size="sm"
              onClick={handleDownload}
              isLoading={isDownloading}
              leftIcon={<Download className="w-4 h-4" />}
            >
              Download File
            </Button>
            <Button variant="secondary" size="sm" onClick={onClose}>
              Close
            </Button>
          </div>
        </div>
      }
    >
      <div className="space-y-5">
        {/* Navigation Tabs */}
        <div className="flex border-b border-slate-200 text-xs font-semibold">
          <button
            onClick={() => setActiveTab('analysis')}
            className={`pb-2.5 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
              activeTab === 'analysis'
                ? 'border-brand-600 text-brand-600'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <Sparkles className="w-3.5 h-3.5" />
            AI Intelligence & Taxonomy ({totalSkills})
          </button>
          <button
            onClick={() => setActiveTab('rawText')}
            className={`pb-2.5 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
              activeTab === 'rawText'
                ? 'border-brand-600 text-brand-600'
                : 'border-transparent text-slate-500 hover:text-slate-800'
            }`}
          >
            <FileText className="w-3.5 h-3.5" />
            Extracted Plain Text
          </button>
        </div>

        {activeTab === 'analysis' ? (
          <div className="space-y-5">
            {/* AI Summary Banner */}
            <div className="p-4 bg-gradient-to-r from-brand-50 to-indigo-50/70 rounded-xl border border-brand-100 shadow-subtle">
              <div className="flex items-center space-x-2 text-xs font-bold text-brand-900 uppercase tracking-wider mb-1.5">
                <Sparkles className="w-4 h-4 text-brand-600" />
                <span>Executive Profile Summary</span>
              </div>
              <p className="text-xs text-slate-700 leading-relaxed font-normal">
                {parsed?.summary ||
                  'Structured summary extracted from document content highlighting primary technical capabilities.'}
              </p>
            </div>

            {/* Categorized Skills Grid */}
            <div>
              <div className="flex items-center justify-between mb-3">
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">
                  Categorized Skill Taxonomy
                </h4>
                <span className="text-[11px] font-semibold text-slate-400">
                  {totalSkills} detected competencies
                </span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {/* Languages */}
                <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200/80">
                  <div className="flex items-center text-xs font-bold text-slate-800 mb-2">
                    <Code2 className="w-3.5 h-3.5 mr-1.5 text-brand-600" />
                    Languages ({skills?.languages?.length || 0})
                  </div>
                  {skills?.languages && skills.languages.length > 0 ? (
                    <div className="flex flex-wrap gap-1.5">
                      {skills.languages.map((s, idx) => (
                        <Badge key={idx} variant="brand" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <span className="text-[11px] text-slate-400 italic">None detected</span>
                  )}
                </div>

                {/* Frameworks */}
                <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200/80">
                  <div className="flex items-center text-xs font-bold text-slate-800 mb-2">
                    <Layers className="w-3.5 h-3.5 mr-1.5 text-sky-600" />
                    Frameworks & Libraries ({skills?.frameworks?.length || 0})
                  </div>
                  {skills?.frameworks && skills.frameworks.length > 0 ? (
                    <div className="flex flex-wrap gap-1.5">
                      {skills.frameworks.map((s, idx) => (
                        <Badge key={idx} variant="sky" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <span className="text-[11px] text-slate-400 italic">None detected</span>
                  )}
                </div>

                {/* Databases */}
                <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200/80">
                  <div className="flex items-center text-xs font-bold text-slate-800 mb-2">
                    <Database className="w-3.5 h-3.5 mr-1.5 text-emerald-600" />
                    Databases & Storage ({skills?.databases?.length || 0})
                  </div>
                  {skills?.databases && skills.databases.length > 0 ? (
                    <div className="flex flex-wrap gap-1.5">
                      {skills.databases.map((s, idx) => (
                        <Badge key={idx} variant="emerald" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <span className="text-[11px] text-slate-400 italic">None detected</span>
                  )}
                </div>

                {/* Tools & Cloud */}
                <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200/80">
                  <div className="flex items-center text-xs font-bold text-slate-800 mb-2">
                    <Cloud className="w-3.5 h-3.5 mr-1.5 text-purple-600" />
                    Cloud, DevOps & Tools ({skills?.toolsAndCloud?.length || 0})
                  </div>
                  {skills?.toolsAndCloud && skills.toolsAndCloud.length > 0 ? (
                    <div className="flex flex-wrap gap-1.5">
                      {skills.toolsAndCloud.map((s, idx) => (
                        <Badge key={idx} variant="purple" size="xs">
                          {s}
                        </Badge>
                      ))}
                    </div>
                  ) : (
                    <span className="text-[11px] text-slate-400 italic">None detected</span>
                  )}
                </div>
              </div>
            </div>

            {/* Strengths & Actionable Improvements */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              {/* Strengths */}
              <div className="p-4 bg-emerald-50/60 rounded-xl border border-emerald-200/80">
                <h4 className="text-xs font-bold uppercase tracking-wider text-emerald-900 mb-2 flex items-center">
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 mr-1.5" />
                  Key Strengths
                </h4>
                {parsed?.strengths && parsed.strengths.length > 0 ? (
                  <ul className="space-y-1.5 text-xs text-slate-700">
                    {parsed.strengths.map((st, idx) => (
                      <li key={idx} className="flex items-start">
                        <span className="text-emerald-500 mr-1.5 font-bold">&bull;</span>
                        <span>{st}</span>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-xs text-slate-500 italic">No specific strengths parsed.</p>
                )}
              </div>

              {/* Improvement Areas */}
              <div className="p-4 bg-amber-50/60 rounded-xl border border-amber-200/80">
                <h4 className="text-xs font-bold uppercase tracking-wider text-amber-900 mb-2 flex items-center">
                  <AlertTriangle className="w-4 h-4 text-amber-600 mr-1.5" />
                  Actionable Improvements
                </h4>
                {parsed?.improvementAreas && parsed.improvementAreas.length > 0 ? (
                  <ul className="space-y-1.5 text-xs text-slate-700">
                    {parsed.improvementAreas.map((imp, idx) => (
                      <li key={idx} className="flex items-start">
                        <span className="text-amber-500 mr-1.5 font-bold">&bull;</span>
                        <span>{imp}</span>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-xs text-slate-500 italic">No improvement suggestions parsed.</p>
                )}
              </div>
            </div>
          </div>
        ) : (
          /* Raw Text View */
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs text-slate-500 font-medium">
                Extracted plain text via Apache PDFBox / Apache POI
              </span>
              <Button
                variant="outline"
                size="xs"
                onClick={handleCopyRawText}
                leftIcon={copied ? <Check className="w-3.5 h-3.5 text-emerald-600" /> : <Copy className="w-3.5 h-3.5" />}
              >
                {copied ? 'Copied to Clipboard' : 'Copy Text'}
              </Button>
            </div>
            <div className="p-4 bg-slate-950 text-slate-200 rounded-xl font-mono text-xs max-h-96 overflow-y-auto whitespace-pre-wrap leading-relaxed border border-slate-800 shadow-inner">
              {resume.rawText || 'No extracted text found for this document.'}
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
};
