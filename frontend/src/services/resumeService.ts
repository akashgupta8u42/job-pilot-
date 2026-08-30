import api from './api.js';
import { PageResponse, ResumeResponse } from '../types/resume.js';
import { MatchResponse } from '../types/match.js';
import { parseResumeData } from '../utils/parsers.js';

export const resumeService = {
  async getResumes(page = 0, size = 10): Promise<PageResponse<ResumeResponse>> {
    const response = await api.get<PageResponse<ResumeResponse>>('/resumes', {
      params: { page, size },
    });
    const content = response.data.content.map((r) => ({
      ...r,
      parsedData: parseResumeData(r.parsedData),
    }));
    return { ...response.data, content };
  },

  async getResume(id: string): Promise<ResumeResponse> {
    const response = await api.get<ResumeResponse>(`/resumes/${id}`);
    return {
      ...response.data,
      parsedData: parseResumeData(response.data.parsedData),
    };
  },

  async uploadResume(file: File): Promise<ResumeResponse> {
    const formData = new FormData();
    formData.append('file', file);
    const response = await api.post<ResumeResponse>('/resumes/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    // Fetch full detail with parsed data
    try {
      const detail = await this.getResume(response.data.id);
      return detail;
    } catch {
      return {
        ...response.data,
        parsedData: parseResumeData(response.data.parsedData),
      };
    }
  },

  async reanalyzeResume(id: string): Promise<ResumeResponse> {
    const response = await api.post<ResumeResponse>(`/resumes/${id}/reanalyze`);
    return {
      ...response.data,
      parsedData: parseResumeData(response.data.parsedData),
    };
  },

  async setPrimaryResume(id: string): Promise<ResumeResponse> {
    const response = await api.patch<ResumeResponse>(`/resumes/${id}/primary`);
    return {
      ...response.data,
      parsedData: parseResumeData(response.data.parsedData),
    };
  },

  async deleteResume(id: string): Promise<void> {
    await api.delete(`/resumes/${id}`);
  },

  async matchWithJob(resumeId: string, jobId: string): Promise<MatchResponse> {
    const response = await api.post<MatchResponse>('/matches/analyze', { resumeId, jobId });
    return response.data;
  },

  getDownloadUrl(id: string): string {
    return `/api/v1/resumes/${id}/download`;
  },

  async downloadResumeFile(id: string, fileName: string): Promise<void> {
    const response = await api.get(`/resumes/${id}/download`, {
      responseType: 'blob',
    });
    const contentType = typeof response.headers['content-type'] === 'string'
      ? response.headers['content-type']
      : 'application/pdf';
    const blob = new Blob([response.data], { type: contentType });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName || 'resume.pdf';
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};
