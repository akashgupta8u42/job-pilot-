import api from './api.js';
import { PageResponse } from '../types/resume.js';
import { JobRequest, JobResponse } from '../types/job.js';
import { parseSkills } from '../utils/parsers.js';

export const jobService = {
  async getJobs(page = 0, size = 10): Promise<PageResponse<JobResponse>> {
    const response = await api.get<PageResponse<JobResponse>>('/jobs', {
      params: { page, size },
    });
    const content = response.data.content.map((j) => ({
      ...j,
      parsedSkills: parseSkills(j.parsedSkills),
    }));
    return { ...response.data, content };
  },

  async getJob(id: string): Promise<JobResponse> {
    const response = await api.get<JobResponse>(`/jobs/${id}`);
    return {
      ...response.data,
      parsedSkills: parseSkills(response.data.parsedSkills),
    };
  },

  async createJob(data: JobRequest): Promise<JobResponse> {
    const response = await api.post<JobResponse>('/jobs', data);
    return {
      ...response.data,
      parsedSkills: parseSkills(response.data.parsedSkills),
    };
  },

  async updateJob(id: string, data: JobRequest): Promise<JobResponse> {
    const response = await api.put<JobResponse>(`/jobs/${id}`, data);
    return {
      ...response.data,
      parsedSkills: parseSkills(response.data.parsedSkills),
    };
  },

  async deleteJob(id: string): Promise<void> {
    await api.delete(`/jobs/${id}`);
  },
};
