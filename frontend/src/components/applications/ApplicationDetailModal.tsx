import React, { useState, useEffect, useCallback } from 'react';
import {
  ApplicationDetailResponse,
  ApplicationResponse,
  ApplicationStatus,
} from '../../types/application.js';
import { InterviewResponse } from '../../types/interview.js';
import { applicationService } from '../../services/applicationService.js';
import { Modal, Badge, Button, Spinner, Alert } from '../common/index.js';
import {
  Building2,
  Calendar,
  Clock,
  Video,
  Plus,
  Trash2,
  History,
  Edit2,
  FileText,
  DollarSign,
} from 'lucide-react';
import { InterviewModal } from '../interviews/InterviewModal.js';

export interface ApplicationDetailModalProps {
  applicationId: string | null;
  isOpen: boolean;
  onClose: () => void;
  onApplicationUpdated: (app: ApplicationResponse) => void;
  onApplicationDeleted: (id: string) => void;
}

const ALL_STATUSES: ApplicationStatus[] = [
  'WISHLIST',
  'APPLIED',
  'SCREENING',
  'INTERVIEWING',
  'OFFER',
  'ACCEPTED',
  'REJECTED',
  'WITHDRAWN',
];

export const ApplicationDetailModal: React.FC<ApplicationDetailModalProps> = ({
  applicationId,
  isOpen,
  onClose,
  onApplicationUpdated,
  onApplicationDeleted,
}) => {
  const [detail, setDetail] = useState<ApplicationDetailResponse | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [statusNote, setStatusNote] = useState('');
  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
  const [isDeletingApp, setIsDeletingApp] = useState(false);

  // Interview sub-modal state
  const [interviewModalOpen, setInterviewModalOpen] = useState(false);
  const [selectedInterview, setSelectedInterview] = useState<InterviewResponse | null>(null);

  const fetchDetail = useCallback(async (id: string) => {
    setIsLoading(true);
    setError(null);
    try {
      const data = await applicationService.getApplication(id);
      setDetail(data);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to load application details.'
      );
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isOpen && applicationId) {
      fetchDetail(applicationId);
      setStatusNote('');
    } else {
      setDetail(null);
      setError(null);
    }
  }, [isOpen, applicationId, fetchDetail]);

  const handleStatusChange = async (newStatus: ApplicationStatus) => {
    if (!detail || detail.status === newStatus || isUpdatingStatus) return;

    setIsUpdatingStatus(true);
    setError(null);
    try {
      const updated = await applicationService.updateStatus(detail.id, {
        status: newStatus,
        note: statusNote.trim() || undefined,
      });
      onApplicationUpdated(updated);
      setStatusNote('');
      // Reload detail to refresh timeline
      await fetchDetail(detail.id);
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to update application status.'
      );
    } finally {
      setIsUpdatingStatus(false);
    }
  };

  const handleDeleteApplication = async () => {
    if (!detail || isDeletingApp) return;
    if (window.confirm(`Are you sure you want to delete this application for ${detail.job.title}?`)) {
      setIsDeletingApp(true);
      try {
        await applicationService.deleteApplication(detail.id);
        onApplicationDeleted(detail.id);
        onClose();
      } catch (err: unknown) {
        const axiosError = err as { response?: { data?: { message?: string } } };
        setError(axiosError.response?.data?.message || 'Failed to delete application.');
      } finally {
        setIsDeletingApp(false);
      }
    }
  };

  const handleDeleteInterview = async (interviewId: string) => {
    if (!detail) return;
    if (window.confirm('Are you sure you want to delete this interview round?')) {
      try {
        await applicationService.deleteInterview(detail.id, interviewId);
        await fetchDetail(detail.id);
      } catch (err: unknown) {
        const axiosError = err as { response?: { data?: { message?: string } } };
        setError(axiosError.response?.data?.message || 'Failed to delete interview round.');
      }
    }
  };

  if (!applicationId) return null;

  return (
    <>
      <Modal
        isOpen={isOpen}
        onClose={onClose}
        title={detail ? detail.job.title : 'Application Details'}
        subtitle={detail ? `${detail.job.company} • Application Lifecycle Pipeline` : ''}
        maxWidth="2xl"
        footer={
          <div className="flex items-center justify-between w-full">
            <Button
              variant="ghost"
              size="sm"
              onClick={handleDeleteApplication}
              disabled={isDeletingApp}
              isLoading={isDeletingApp}
              className="text-rose-600 hover:bg-rose-50"
              leftIcon={<Trash2 className="w-4 h-4" />}
            >
              Delete Application
            </Button>
            <Button variant="secondary" size="sm" onClick={onClose}>
              Close
            </Button>
          </div>
        }
      >
        {error && (
          <Alert variant="error" className="mb-4" onClose={() => setError(null)}>
            {error}
          </Alert>
        )}

        {isLoading || !detail ? (
          <div className="py-14 flex flex-col items-center justify-center">
            <Spinner size="lg" />
            <p className="mt-2.5 text-xs text-zinc-500 font-medium">Loading timeline and details...</p>
          </div>
        ) : (
          <div className="space-y-4">
            {/* Status Control Panel */}
            <div className="p-3.5 bg-zinc-50/80 rounded-lg border border-zinc-200/80 space-y-2.5 shadow-subtle">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <span className="text-xs font-semibold text-zinc-800">
                  Current Pipeline Stage
                </span>
                <select
                  value={detail.status}
                  onChange={(e) => handleStatusChange(e.target.value as ApplicationStatus)}
                  disabled={isUpdatingStatus}
                  className="bg-white border border-zinc-300 rounded-md px-2.5 py-1 text-xs font-medium uppercase text-zinc-900 focus:outline-none focus:ring-2 focus:ring-zinc-900 shadow-sm cursor-pointer font-mono"
                >
                  {ALL_STATUSES.map((st) => (
                    <option key={st} value={st}>
                      {st}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex gap-2">
                <input
                  type="text"
                  placeholder="Optional status transition note (e.g. 'Passed technical interview')..."
                  value={statusNote}
                  onChange={(e) => setStatusNote(e.target.value)}
                  className="flex-1 text-xs border border-zinc-300 rounded-md px-3 py-1.5 bg-white text-zinc-900 placeholder:text-zinc-400 focus:outline-none focus:ring-2 focus:ring-zinc-900/10 focus:border-zinc-900"
                />
              </div>
            </div>

            {/* Application Overview Cards */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
              <div className="p-3 bg-white rounded-lg border border-zinc-200/80 space-y-1 shadow-subtle">
                <span className="text-[10px] font-mono text-zinc-400 uppercase">Target Job</span>
                <p className="font-semibold text-zinc-900 text-xs">{detail.job.title}</p>
                <p className="text-zinc-600 flex items-center font-medium">
                  <Building2 className="w-3.5 h-3.5 mr-1 text-zinc-400 shrink-0" />
                  {detail.job.company}
                </p>
                {detail.job.salaryRange && (
                  <p className="text-emerald-700 font-semibold flex items-center pt-0.5 font-mono">
                    <DollarSign className="w-3.5 h-3.5 mr-0.5 text-emerald-600" />
                    {detail.job.salaryRange}
                  </p>
                )}
              </div>

              <div className="p-3 bg-white rounded-lg border border-zinc-200/80 space-y-1 shadow-subtle">
                <span className="text-[10px] font-mono text-zinc-400 uppercase">
                  Linked Resume
                </span>
                {detail.resume ? (
                  <>
                    <p className="font-semibold text-zinc-900 text-xs truncate flex items-center gap-1.5">
                      <FileText className="w-3.5 h-3.5 text-zinc-500 shrink-0" />
                      <span className="truncate">{detail.resume.fileName}</span>
                    </p>
                    <p className="text-zinc-500 font-medium">
                      {detail.resume.isPrimary ? 'Primary Candidate Profile' : 'Custom Resume'}
                    </p>
                  </>
                ) : (
                  <p className="text-zinc-400 italic pt-0.5 font-medium">No resume attached</p>
                )}
              </div>
            </div>

            {/* Interview Rounds */}
            <div>
              <div className="flex items-center justify-between mb-2.5">
                <h4 className="text-xs font-semibold text-zinc-800 flex items-center">
                  <Calendar className="w-3.5 h-3.5 text-purple-600 mr-1.5" />
                  Interview Rounds ({detail.interviews.length})
                </h4>
                <Button
                  variant="outline"
                  size="xs"
                  onClick={() => {
                    setSelectedInterview(null);
                    setInterviewModalOpen(true);
                  }}
                  leftIcon={<Plus className="w-3 h-3" />}
                >
                  Schedule Round
                </Button>
              </div>

              {detail.interviews.length > 0 ? (
                <div className="space-y-2">
                  {detail.interviews.map((intw) => (
                    <div
                      key={intw.id}
                      className="p-3 bg-purple-50/40 rounded-lg border border-purple-100 flex items-start justify-between gap-3 text-xs shadow-subtle"
                    >
                      <div className="space-y-1 min-w-0">
                        <div className="flex items-center space-x-2 flex-wrap gap-y-1">
                          <span className="font-semibold text-zinc-900">{intw.roundName}</span>
                          <Badge variant="purple" size="xs">
                            {intw.interviewType}
                          </Badge>
                        </div>
                        <p className="text-zinc-600 flex items-center gap-2 font-medium">
                          <span className="flex items-center font-mono text-[11px]">
                            <Clock className="w-3 h-3 mr-1 text-zinc-400 shrink-0" />
                            {new Date(intw.scheduledAt).toLocaleString([], {
                              month: 'short',
                              day: 'numeric',
                              hour: '2-digit',
                              minute: '2-digit',
                            })}{' '}
                            ({intw.durationMinutes} min)
                          </span>
                          {intw.interviewerNames && <span>&bull; With: {intw.interviewerNames}</span>}
                        </p>
                        {intw.notes && (
                          <p className="text-[11px] text-zinc-600 italic mt-0.5 leading-relaxed font-sans">
                            &ldquo;{intw.notes}&rdquo;
                          </p>
                        )}
                        {intw.meetingLink && (
                          <a
                            href={intw.meetingLink}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center text-zinc-900 hover:text-black font-semibold text-[11px] mt-1 gap-1"
                          >
                            <Video className="w-3.5 h-3.5 text-zinc-700" />
                            Join Video Call
                          </a>
                        )}
                      </div>

                      <div className="flex items-center space-x-1 shrink-0">
                        <button
                          onClick={() => {
                            setSelectedInterview(intw);
                            setInterviewModalOpen(true);
                          }}
                          className="p-1 text-zinc-400 hover:text-zinc-700 rounded hover:bg-white transition-colors cursor-pointer"
                          title="Edit interview"
                        >
                          <Edit2 className="w-3.5 h-3.5" />
                        </button>
                        <button
                          onClick={() => handleDeleteInterview(intw.id)}
                          className="p-1 text-zinc-400 hover:text-rose-600 rounded hover:bg-white transition-colors cursor-pointer"
                          title="Delete interview"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="p-3.5 bg-zinc-50 rounded-lg border border-zinc-200/80 text-center text-xs text-zinc-400 font-medium">
                  No interview rounds scheduled yet. Click &quot;Schedule Round&quot; to add sessions.
                </div>
              )}
            </div>

            {/* Timeline Event History */}
            <div>
              <h4 className="text-xs font-semibold text-zinc-800 mb-2.5 flex items-center">
                <History className="w-3.5 h-3.5 text-zinc-500 mr-1.5" />
                Pipeline Timeline History
              </h4>
              <div className="relative pl-4 space-y-3 before:absolute before:left-1.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-zinc-200">
                {detail.timeline.map((evt) => (
                  <div key={evt.id} className="relative text-xs">
                    <div className="absolute -left-4 mt-1 w-2 h-2 rounded-full bg-zinc-900 ring-4 ring-white" />
                    <div className="text-[10px] text-zinc-400 font-mono">
                      {new Date(evt.eventDate).toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' })}{' '}
                      at {new Date(evt.eventDate).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </div>
                    <p className="font-semibold text-zinc-900 mt-0.5 flex items-center gap-1.5 flex-wrap">
                      <span>Stage set to</span>
                      <Badge variant="slate" size="xs">{evt.newStatus}</Badge>
                      {evt.previousStatus && (
                        <span className="text-zinc-500 font-normal inline-flex items-center gap-1 text-[11px]">
                          (from <Badge variant="slate" size="xs">{evt.previousStatus}</Badge>)
                        </span>
                      )}
                    </p>
                    {evt.note && (
                      <p className="text-zinc-600 text-[11px] italic mt-1 bg-zinc-50 p-1.5 rounded-md border border-zinc-100 leading-relaxed font-sans">
                        &ldquo;{evt.note}&rdquo;
                      </p>
                    )}
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </Modal>

      {/* Schedule/Edit Interview Round Modal */}
      {detail && (
        <InterviewModal
          applicationId={detail.id}
          isOpen={interviewModalOpen}
          onClose={() => setInterviewModalOpen(false)}
          onSuccess={async () => {
            await fetchDetail(detail.id);
          }}
          initialInterview={selectedInterview}
        />
      )}
    </>
  );
};
