import api from './api.js';
import {
  ApplicationDetailResponse,
  ApplicationRequest,
  ApplicationResponse,
  ApplicationStatus,
  ApplicationStatusUpdateRequest,
  ApplicationUpdateRequest,
} from '../types/application.js';
import { InterviewRequest, InterviewResponse } from '../types/interview.js';

export const applicationService = {
  async getApplications(status?: ApplicationStatus, page = 0, size = 100): Promise<ApplicationResponse[]> {
    const response = await api.get<unknown>('/applications', {
      params: { ...(status ? { status } : {}), page, size },
    });
    const data = response.data;
    if (Array.isArray(data)) {
      return data as ApplicationResponse[];
    }
    if (data && typeof data === 'object' && 'content' in data && Array.isArray((data as { content: unknown[] }).content)) {
      return (data as { content: ApplicationResponse[] }).content;
    }
    return [];
  },

  async getApplication(id: string): Promise<ApplicationDetailResponse> {
    const response = await api.get<ApplicationDetailResponse>(`/applications/${id}`);
    return response.data;
  },

  async createApplication(data: ApplicationRequest): Promise<ApplicationResponse> {
    const response = await api.post<ApplicationResponse>('/applications', data);
    return response.data;
  },

  async updateStatus(
    id: string,
    data: ApplicationStatusUpdateRequest
  ): Promise<ApplicationResponse> {
    const response = await api.patch<ApplicationResponse>(`/applications/${id}/status`, data);
    return response.data;
  },

  async updateApplication(
    id: string,
    data: ApplicationUpdateRequest
  ): Promise<ApplicationResponse> {
    const response = await api.put<ApplicationResponse>(`/applications/${id}`, data);
    return response.data;
  },

  async deleteApplication(id: string): Promise<void> {
    await api.delete(`/applications/${id}`);
  },

  async scheduleInterview(
    applicationId: string,
    data: InterviewRequest
  ): Promise<InterviewResponse> {
    const response = await api.post<InterviewResponse>(
      `/applications/${applicationId}/interviews`,
      data
    );
    return response.data;
  },

  async updateInterview(
    applicationId: string,
    interviewId: string,
    data: InterviewRequest
  ): Promise<InterviewResponse> {
    const response = await api.put<InterviewResponse>(
      `/applications/${applicationId}/interviews/${interviewId}`,
      data
    );
    return response.data;
  },

  async deleteInterview(applicationId: string, interviewId: string): Promise<void> {
    await api.delete(`/applications/${applicationId}/interviews/${interviewId}`);
  },
};
