import React, { useState, useEffect } from 'react';
import { InterviewRequest, InterviewResponse, InterviewType } from '../../types/interview.js';
import { applicationService } from '../../services/applicationService.js';
import { Modal, Input, Button, Alert } from '../common/index.js';
import { Calendar, Clock, Video, User, FileText } from 'lucide-react';

export interface InterviewModalProps {
  applicationId: string;
  isOpen: boolean;
  onClose: () => void;
  onSuccess: (savedInterview: InterviewResponse) => void;
  initialInterview?: InterviewResponse | null;
}

const INTERVIEW_TYPES: Array<{ value: InterviewType; label: string }> = [
  { value: 'PHONE_SCREEN', label: 'Phone / Recruiter Screen' },
  { value: 'TECHNICAL', label: 'Technical / Live Coding Round' },
  { value: 'SYSTEM_DESIGN', label: 'System Design & Architecture' },
  { value: 'BEHAVIORAL', label: 'Behavioral & Leadership Principles' },
  { value: 'HIRING_MANAGER', label: 'Hiring Manager Interview' },
  { value: 'FINAL_ROUND', label: 'Final Executive Round' },
];

export const InterviewModal: React.FC<InterviewModalProps> = ({
  applicationId,
  isOpen,
  onClose,
  onSuccess,
  initialInterview,
}) => {
  const [roundName, setRoundName] = useState('');
  const [interviewType, setInterviewType] = useState<InterviewType>('TECHNICAL');
  const [scheduledAt, setScheduledAt] = useState('');
  const [durationMinutes, setDurationMinutes] = useState(60);
  const [interviewerNames, setInterviewerNames] = useState('');
  const [meetingLink, setMeetingLink] = useState('');
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (initialInterview) {
      setRoundName(initialInterview.roundName);
      setInterviewType(initialInterview.interviewType);
      try {
        const d = new Date(initialInterview.scheduledAt);
        const localIso = new Date(d.getTime() - d.getTimezoneOffset() * 60000)
          .toISOString()
          .slice(0, 16);
        setScheduledAt(localIso);
      } catch {
        setScheduledAt('');
      }
      setDurationMinutes(initialInterview.durationMinutes);
      setInterviewerNames(initialInterview.interviewerNames || '');
      setMeetingLink(initialInterview.meetingLink || '');
      setNotes(initialInterview.notes || '');
    } else {
      setRoundName('');
      setInterviewType('TECHNICAL');
      const tomorrow = new Date();
      tomorrow.setDate(tomorrow.getDate() + 1);
      tomorrow.setHours(10, 0, 0, 0);
      const localIso = new Date(tomorrow.getTime() - tomorrow.getTimezoneOffset() * 60000)
        .toISOString()
        .slice(0, 16);
      setScheduledAt(localIso);
      setDurationMinutes(60);
      setInterviewerNames('');
      setMeetingLink('');
      setNotes('');
    }
    setError(null);
  }, [initialInterview, isOpen]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!roundName.trim() || !scheduledAt) {
      setError('Round name and scheduled date/time are required.');
      return;
    }

    let isoDate: string;
    try {
      isoDate = new Date(scheduledAt).toISOString();
    } catch {
      setError('Invalid date/time format.');
      return;
    }

    const payload: InterviewRequest = {
      roundName: roundName.trim(),
      interviewType,
      scheduledAt: isoDate,
      durationMinutes: Number(durationMinutes) || 60,
      interviewerNames: interviewerNames.trim() || undefined,
      meetingLink: meetingLink.trim() || undefined,
      notes: notes.trim() || undefined,
    };

    setIsSubmitting(true);
    try {
      let saved: InterviewResponse;
      if (initialInterview) {
        saved = await applicationService.updateInterview(
          applicationId,
          initialInterview.id,
          payload
        );
      } else {
        saved = await applicationService.scheduleInterview(applicationId, payload);
      }
      onSuccess(saved);
      onClose();
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      setError(
        axiosError.response?.data?.message || 'Failed to save interview round. Please try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={initialInterview ? 'Edit Interview Round' : 'Schedule Interview Round'}
      subtitle="Scheduled interviews automatically synchronize with your Dashboard Command Center overview"
      maxWidth="lg"
      footer={
        <>
          <Button variant="outline" size="xs" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button
            variant="primary"
            size="xs"
            onClick={handleSubmit}
            disabled={isSubmitting}
            isLoading={isSubmitting}
            leftIcon={<Calendar className="w-3.5 h-3.5" />}
          >
            {initialInterview ? 'Update Interview' : 'Schedule Round'}
          </Button>
        </>
      }
    >
      <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
        {error && (
          <Alert variant="error" onClose={() => setError(null)}>
            {error}
          </Alert>
        )}

        <Input
          label="Round Name / Title"
          required
          placeholder="e.g. Round 1: Live Coding & Data Structures"
          value={roundName}
          onChange={(e) => setRoundName(e.target.value)}
          leftIcon={<FileText className="w-3.5 h-3.5 text-zinc-400" />}
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div className="flex flex-col space-y-1">
            <label className="block text-xs font-medium text-zinc-700">
              Interview Type
            </label>
            <select
              value={interviewType}
              onChange={(e) => setInterviewType(e.target.value as InterviewType)}
              className="block w-full rounded-md text-xs font-medium border border-zinc-200 py-1.5 px-2.5 text-zinc-900 bg-white focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle cursor-pointer"
            >
              {INTERVIEW_TYPES.map((t) => (
                <option key={t.value} value={t.value}>
                  {t.label}
                </option>
              ))}
            </select>
          </div>

          <Input
            label="Duration (Minutes)"
            type="number"
            min={15}
            max={240}
            step={15}
            required
            value={durationMinutes}
            onChange={(e) => setDurationMinutes(Number(e.target.value))}
            leftIcon={<Clock className="w-3.5 h-3.5 text-zinc-400" />}
          />
        </div>

        <Input
          label="Scheduled Date & Time"
          type="datetime-local"
          required
          value={scheduledAt}
          onChange={(e) => setScheduledAt(e.target.value)}
          leftIcon={<Calendar className="w-3.5 h-3.5 text-zinc-400" />}
        />

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <Input
            label="Interviewer Names / Title"
            placeholder="e.g. Staff Architect, Engineering Manager"
            value={interviewerNames}
            onChange={(e) => setInterviewerNames(e.target.value)}
            leftIcon={<User className="w-3.5 h-3.5 text-zinc-400" />}
          />

          <Input
            label="Meeting Video Link"
            placeholder="https://meet.google.com/xyz-abc"
            value={meetingLink}
            onChange={(e) => setMeetingLink(e.target.value)}
            leftIcon={<Video className="w-3.5 h-3.5 text-zinc-400" />}
          />
        </div>

        <div className="flex flex-col space-y-1">
          <label className="block text-xs font-medium text-zinc-700">
            Preparation Notes
          </label>
          <textarea
            rows={3}
            placeholder="Core topics to prepare, questions for the team, architecture diagrams..."
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            className="block w-full rounded-md text-xs border border-zinc-200 p-2.5 text-zinc-900 bg-white placeholder:text-zinc-400 focus:border-zinc-900 focus:ring-1 focus:ring-zinc-900 focus:outline-none shadow-subtle leading-relaxed font-sans"
          />
        </div>
      </form>
    </Modal>
  );
};
