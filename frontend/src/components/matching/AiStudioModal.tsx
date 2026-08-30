import React, { useState, useEffect } from 'react';
import { Modal, Badge, Button, Spinner, Alert } from '../common/index.js';
import {
  aiGeneratorService,
  CoverLetterRequest,
  BulletTailorRequest,
  InterviewQuestionItem,
} from '../../services/aiGeneratorService.js';
import {
  Sparkles,
  FileText,
  Copy,
  Check,
  ListOrdered,
  HelpCircle,
  Key,
  ChevronRight,
  RefreshCw,
  Download,
  Layers,
} from 'lucide-react';

export interface AiStudioModalProps {
  isOpen: boolean;
  onClose: () => void;
  jobTitle: string;
  companyName: string;
  jobDescription?: string;
  matchedSkills?: string[];
  missingSkills?: string[];
  candidateName?: string;
  initialTab?: 'coverLetter' | 'bullets' | 'interviewPrep';
}

export const AiStudioModal: React.FC<AiStudioModalProps> = ({
  isOpen,
  onClose,
  jobTitle,
  companyName,
  jobDescription = '',
  matchedSkills = [],
  missingSkills = [],
  candidateName = 'Alex Rivera',
  initialTab = 'coverLetter',
}) => {
  const [activeTab, setActiveTab] = useState<'coverLetter' | 'bullets' | 'interviewPrep'>(initialTab);
  const [coverLetterText, setCoverLetterText] = useState('');
  const [currentStyleName, setCurrentStyleName] = useState('');
  const [bulletsList, setBulletsList] = useState<string[]>([]);
  const [bulletsVariationLabel, setBulletsVariationLabel] = useState('');
  const [interviewQuestions, setInterviewQuestions] = useState<InterviewQuestionItem[]>([]);
  const [interviewVariationLabel, setInterviewVariationLabel] = useState('');

  const [seedCounter, setSeedCounter] = useState(0);
  const [isLoading, setIsLoading] = useState(false);
  const [copiedIndex, setCopiedIndex] = useState<string | null>(null);
  const [apiKeyInput, setApiKeyInput] = useState('');
  const [showApiKeySettings, setShowApiKeySettings] = useState(false);
  const [savedKeySuccess, setSavedKeySuccess] = useState(false);

  useEffect(() => {
    if (isOpen) {
      setActiveTab(initialTab);
      generateContent(initialTab, 0);
      const existing = localStorage.getItem('jobpilot_gemini_api_key') || '';
      setApiKeyInput(existing);
    }
  }, [isOpen, initialTab, jobTitle, companyName]);

  const generateContent = async (
    tab: 'coverLetter' | 'bullets' | 'interviewPrep',
    seed: number
  ) => {
    setIsLoading(true);
    try {
      if (tab === 'coverLetter') {
        const payload: CoverLetterRequest = {
          candidateName,
          jobTitle,
          companyName,
          jobDescription,
          matchedSkills: matchedSkills.length > 0 ? matchedSkills : ['Java', 'Spring Boot', 'PostgreSQL'],
          missingSkills,
          styleVariation: seed,
        };
        const result = await aiGeneratorService.generateCoverLetter(payload);
        setCoverLetterText(result.text);
        setCurrentStyleName(result.styleName);
      } else if (tab === 'bullets') {
        const payload: BulletTailorRequest = {
          jobTitle,
          companyName,
          targetSkills: [...missingSkills, ...matchedSkills].slice(0, 5),
          variationIndex: seed,
        };
        const result = await aiGeneratorService.generateTailoredBullets(payload);
        setBulletsList(result.bullets);
        setBulletsVariationLabel(result.variationLabel);
      } else if (tab === 'interviewPrep') {
        const result = await aiGeneratorService.generateInterviewPrep({
          jobTitle,
          companyName,
          requiredSkills: [...matchedSkills, ...missingSkills].slice(0, 5),
          variationIndex: seed,
        });
        setInterviewQuestions(result.questions);
        setInterviewVariationLabel(result.variationLabel);
      }
    } finally {
      setIsLoading(false);
    }
  };

  const handleRegenerate = () => {
    const nextSeed = seedCounter + 1;
    setSeedCounter(nextSeed);
    generateContent(activeTab, nextSeed);
  };

  const handleTabSwitch = (tab: 'coverLetter' | 'bullets' | 'interviewPrep') => {
    setActiveTab(tab);
    generateContent(tab, seedCounter);
  };

  const handleCopy = (text: string, id: string) => {
    navigator.clipboard.writeText(text);
    setCopiedIndex(id);
    setTimeout(() => setCopiedIndex(null), 2000);
  };

  const handleDownloadCoverLetter = () => {
    const blob = new Blob([coverLetterText], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `Cover_Letter_${companyName.replace(/\s+/g, '_')}_${jobTitle.replace(/\s+/g, '_')}.txt`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  };

  const handleSaveApiKey = () => {
    if (apiKeyInput.trim()) {
      localStorage.setItem('jobpilot_gemini_api_key', apiKeyInput.trim());
    } else {
      localStorage.removeItem('jobpilot_gemini_api_key');
    }
    setSavedKeySuccess(true);
    setTimeout(() => setSavedKeySuccess(false), 2000);
    setShowApiKeySettings(false);
    generateContent(activeTab, seedCounter);
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title="AI Career Studio"
      subtitle={`${jobTitle} at ${companyName} • Generative Cover Letters, STAR Bullets & Interview Prep`}
      maxWidth="2xl"
      footer={
        <div className="flex flex-wrap items-center justify-between w-full gap-2">
          <button
            onClick={() => setShowApiKeySettings(!showApiKeySettings)}
            className="text-[11px] font-mono text-zinc-500 hover:text-zinc-800 flex items-center gap-1.5 cursor-pointer"
          >
            <Key className="w-3.5 h-3.5 text-zinc-400" />
            <span>Gemini API Key Settings</span>
          </button>
          <div className="flex items-center space-x-2">
            <Button
              variant="outline"
              size="xs"
              onClick={handleRegenerate}
              isLoading={isLoading}
              leftIcon={<RefreshCw className={`w-3.5 h-3.5 text-zinc-700 ${isLoading ? 'animate-spin' : ''}`} />}
            >
              Regenerate Variation
            </Button>
            <Button variant="secondary" size="xs" onClick={onClose}>
              Close
            </Button>
          </div>
        </div>
      }
    >
      <div className="space-y-4">
        {/* API Key Drawer */}
        {showApiKeySettings && (
          <div className="p-3.5 bg-zinc-950 text-white rounded-lg border border-zinc-800 space-y-2.5 animate-slide-up">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold flex items-center gap-1.5">
                <Key className="w-3.5 h-3.5 text-zinc-300" />
                Custom Google Gemini API Key (Optional)
              </span>
              <span className="text-[10px] font-mono text-zinc-400">Stored locally in browser</span>
            </div>
            <p className="text-[11px] text-zinc-400 leading-relaxed font-sans">
              JobPilot includes an offline multi-style generative engine. To stream directly from Google Gemini 1.5 Flash, paste your API key:
            </p>
            <div className="flex gap-2">
              <input
                type="password"
                placeholder="AIzaSy..."
                value={apiKeyInput}
                onChange={(e) => setApiKeyInput(e.target.value)}
                className="flex-1 text-xs bg-zinc-900 border border-zinc-700 rounded-md px-2.5 py-1.5 text-white font-mono focus:outline-none focus:ring-1 focus:ring-zinc-400"
              />
              <Button variant="primary" size="xs" onClick={handleSaveApiKey}>
                Save Key
              </Button>
            </div>
          </div>
        )}

        {savedKeySuccess && (
          <Alert variant="success" onClose={() => setSavedKeySuccess(false)}>
            Gemini API key updated successfully!
          </Alert>
        )}

        {/* Tab Navigation */}
        <div className="flex border-b border-zinc-200 text-xs font-semibold">
          <button
            onClick={() => handleTabSwitch('coverLetter')}
            className={`pb-2 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
              activeTab === 'coverLetter'
                ? 'border-zinc-900 text-zinc-900 font-semibold'
                : 'border-transparent text-zinc-500 hover:text-zinc-800'
            }`}
          >
            <FileText className="w-3.5 h-3.5" />
            Tailored Cover Letter
          </button>
          <button
            onClick={() => handleTabSwitch('bullets')}
            className={`pb-2 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
              activeTab === 'bullets'
                ? 'border-zinc-900 text-zinc-900 font-semibold'
                : 'border-transparent text-zinc-500 hover:text-zinc-800'
            }`}
          >
            <ListOrdered className="w-3.5 h-3.5" />
            Resume STAR Bullets
          </button>
          <button
            onClick={() => handleTabSwitch('interviewPrep')}
            className={`pb-2 px-3 border-b-2 transition-colors flex items-center gap-1.5 cursor-pointer ${
              activeTab === 'interviewPrep'
                ? 'border-zinc-900 text-zinc-900 font-semibold'
                : 'border-transparent text-zinc-500 hover:text-zinc-800'
            }`}
          >
            <HelpCircle className="w-3.5 h-3.5" />
            Interview Question Q&A
          </button>
        </div>

        {isLoading ? (
          <div className="py-14 flex flex-col items-center justify-center">
            <Spinner size="lg" />
            <p className="mt-2.5 text-xs text-zinc-500 font-mono">
              Synthesizing tailored AI career content for {jobTitle}...
            </p>
          </div>
        ) : (
          <div>
            {/* Tab 1: Cover Letter */}
            {activeTab === 'coverLetter' && (
              <div className="space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] font-mono text-zinc-500">
                      Tailored for {companyName}
                    </span>
                    {currentStyleName && (
                      <span className="text-[11px] font-medium bg-zinc-100 text-zinc-700 px-2 py-0.5 rounded border border-zinc-200/60 font-mono flex items-center gap-1">
                        <Layers className="w-3 h-3 text-zinc-500" />
                        {currentStyleName}
                      </span>
                    )}
                  </div>

                  <div className="flex items-center gap-1.5">
                    <Button
                      variant="outline"
                      size="xs"
                      onClick={handleDownloadCoverLetter}
                      leftIcon={<Download className="w-3 h-3 text-zinc-500" />}
                      title="Download as .txt"
                    >
                      Download
                    </Button>
                    <Button
                      variant="outline"
                      size="xs"
                      onClick={() => handleCopy(coverLetterText, 'cover-letter')}
                      leftIcon={
                        copiedIndex === 'cover-letter' ? (
                          <Check className="w-3 h-3 text-emerald-600" />
                        ) : (
                          <Copy className="w-3 h-3" />
                        )
                      }
                    >
                      {copiedIndex === 'cover-letter' ? 'Copied' : 'Copy Cover Letter'}
                    </Button>
                  </div>
                </div>

                <div className="p-4 bg-zinc-50 rounded-lg border border-zinc-200/80 text-xs text-zinc-800 whitespace-pre-wrap leading-relaxed font-sans shadow-inner max-h-96 overflow-y-auto">
                  {coverLetterText}
                </div>
              </div>
            )}

            {/* Tab 2: STAR Bullets */}
            {activeTab === 'bullets' && (
              <div className="space-y-2.5">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] font-mono text-zinc-500">
                      Quantifiable STAR resume bullets
                    </span>
                    {bulletsVariationLabel && (
                      <span className="text-[11px] font-medium bg-emerald-50 text-emerald-700 px-2 py-0.5 rounded border border-emerald-200/80 font-mono flex items-center gap-1">
                        <Sparkles className="w-3 h-3 text-emerald-600" />
                        {bulletsVariationLabel}
                      </span>
                    )}
                  </div>

                  <Button
                    variant="outline"
                    size="xs"
                    onClick={() => handleCopy(bulletsList.join('\n'), 'all-bullets')}
                    leftIcon={
                      copiedIndex === 'all-bullets' ? (
                        <Check className="w-3 h-3 text-emerald-600" />
                      ) : (
                        <Copy className="w-3 h-3" />
                      )
                    }
                  >
                    {copiedIndex === 'all-bullets' ? 'Copied All' : 'Copy All Bullets'}
                  </Button>
                </div>

                <div className="space-y-2">
                  {bulletsList.map((bullet, idx) => (
                    <div
                      key={idx}
                      className="p-3 bg-zinc-50 rounded-md border border-zinc-200/80 flex items-start justify-between gap-3 text-xs shadow-subtle hover:bg-white transition-all group"
                    >
                      <p className="text-zinc-800 leading-relaxed font-sans flex-1">
                        {bullet}
                      </p>
                      <button
                        onClick={() => handleCopy(bullet, `bullet-${idx}`)}
                        className="text-zinc-400 hover:text-zinc-700 p-1 rounded hover:bg-zinc-100 transition-colors shrink-0 cursor-pointer"
                        title="Copy bullet"
                      >
                        {copiedIndex === `bullet-${idx}` ? (
                          <Check className="w-3 h-3 text-emerald-600" />
                        ) : (
                          <Copy className="w-3 h-3" />
                        )}
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Tab 3: Interview Q&A */}
            {activeTab === 'interviewPrep' && (
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-mono text-zinc-500">
                    Anticipated interview scenarios & talking points
                  </span>
                  {interviewVariationLabel && (
                    <span className="text-[11px] font-medium bg-purple-50 text-purple-700 px-2 py-0.5 rounded border border-purple-200/80 font-mono">
                      {interviewVariationLabel}
                    </span>
                  )}
                </div>

                <div className="space-y-2.5 max-h-96 overflow-y-auto pr-1">
                  {interviewQuestions.map((item, idx) => (
                    <div
                      key={idx}
                      className="p-3.5 bg-purple-50/40 rounded-lg border border-purple-100 space-y-1.5 text-xs"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <h5 className="font-semibold text-zinc-900 text-xs">
                          {idx + 1}. {item.question}
                        </h5>
                        <Badge variant="purple" size="xs">
                          {item.category}
                        </Badge>
                      </div>

                      <div className="space-y-1 pt-1 border-t border-purple-100/60">
                        <span className="text-[10px] font-mono uppercase font-semibold text-purple-800">
                          Recommended Talking Points:
                        </span>
                        <ul className="space-y-1 text-[11px] text-zinc-700 font-sans">
                          {item.talkingPoints.map((tp, pIdx) => (
                            <li key={pIdx} className="flex items-start gap-1.5">
                              <ChevronRight className="w-3 h-3 text-purple-500 shrink-0 mt-0.5" />
                              <span>{tp}</span>
                            </li>
                          ))}
                        </ul>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </Modal>
  );
};
