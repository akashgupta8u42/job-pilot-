export type InterviewType =
  | 'PHONE_SCREEN'
  | 'TECHNICAL'
  | 'SYSTEM_DESIGN'
  | 'BEHAVIORAL'
  | 'HIRING_MANAGER'
  | 'FINAL_ROUND';

export interface InterviewRequest {
  roundName: string;
  interviewType: InterviewType;
  scheduledAt: string;
  durationMinutes: number;
  interviewerNames?: string;
  meetingLink?: string;
  notes?: string;
}

export interface InterviewResponse {
  id: string;
  applicationId: string;
  roundName: string;
  interviewType: InterviewType;
  scheduledAt: string;
  durationMinutes: number;
  interviewerNames?: string;
  meetingLink?: string;
  notes?: string;
  completed: boolean;
  createdAt: string;
  updatedAt: string;
}
