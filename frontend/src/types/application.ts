import { JobResponse } from './job.js';
import { ResumeResponse } from './resume.js';
import { InterviewResponse } from './interview.js';

export type ApplicationStatus =
  | 'WISHLIST'
  | 'APPLIED'
  | 'SCREENING'
  | 'INTERVIEWING'
  | 'OFFER'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'WITHDRAWN';

export interface ApplicationRequest {
  jobId: string;
  resumeId?: string;
  status?: ApplicationStatus;
  notes?: string;
}

export interface ApplicationStatusUpdateRequest {
  status: ApplicationStatus;
  note?: string;
}

export interface ApplicationUpdateRequest {
  resumeId?: string;
  notes?: string;
}

export interface TimelineEventResponse {
  id: string;
  previousStatus?: ApplicationStatus;
  newStatus: ApplicationStatus;
  note?: string;
  eventDate: string;
}

export interface ApplicationResponse {
  id: string;
  jobId: string;
  jobTitle: string;
  company: string;
  resumeId?: string;
  status: ApplicationStatus;
  appliedDate?: string;
  notes?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApplicationDetailResponse {
  id: string;
  status: ApplicationStatus;
  appliedDate?: string;
  notes?: string;
  job: JobResponse;
  resume?: ResumeResponse;
  timeline: TimelineEventResponse[];
  interviews: InterviewResponse[];
  createdAt: string;
  updatedAt: string;
}
