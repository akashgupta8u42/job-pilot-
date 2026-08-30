package com.jobpilot.ai;

import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.ai.ResumeAnalysisResult;

public interface AiClient {
    ResumeAnalysisResult analyzeResume(String rawResumeText);
    JobRequirementsResult extractJobRequirements(String rawJobDescription);
    JobMatchResult matchResumeToJob(String rawResumeText, String rawJobDescription);
}
