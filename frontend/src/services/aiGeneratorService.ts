/**
 * AI Generation Service for Cover Letters, Resume Bullet Tailoring, and Interview Prep
 * Supports live Google Gemini API generation with rich multi-style generative fallback engines.
 */

export interface CoverLetterRequest {
  candidateName: string;
  jobTitle: string;
  companyName: string;
  jobDescription?: string;
  matchedSkills: string[];
  missingSkills?: string[];
  resumeSummary?: string;
  styleVariation?: number; // 0 = Executive Results, 1 = Technical Architecture, 2 = Product Velocity
}

export interface BulletTailorRequest {
  jobTitle: string;
  companyName: string;
  targetSkills: string[];
  currentRoleOrExperience?: string;
  variationIndex?: number;
}

export interface InterviewCheatSheetRequest {
  jobTitle: string;
  companyName: string;
  requiredSkills: string[];
  variationIndex?: number;
}

export interface InterviewQuestionItem {
  question: string;
  category: 'Technical' | 'System Design' | 'Behavioral' | 'Architecture';
  talkingPoints: string[];
}

export interface AiResumeAnalysisRequest {
  rawText: string;
  fileName: string;
  skills?: {
    languages?: string[];
    frameworks?: string[];
    databases?: string[];
    toolsAndCloud?: string[];
  };
  variationIndex?: number;
}

export interface AiResumeAnalysisResponse {
  summary: string;
  strengths: string[];
  growthAreas: string[];
  atsScore: number;
  metricsRatio: number;
  detectedVerbs: string[];
  perspectiveLabel: string;
}

class AiGeneratorService {
  private getApiKey(): string {
    const metaEnv = (import.meta as unknown as { env?: Record<string, string> })?.env;
    return (
      metaEnv?.VITE_GEMINI_API_KEY ||
      localStorage.getItem('jobpilot_gemini_api_key') ||
      ''
    );
  }

  /**
   * Generates a tailored, professional cover letter with multi-style variation support
   */
  public async generateCoverLetter(req: CoverLetterRequest): Promise<{ text: string; styleName: string }> {
    const apiKey = this.getApiKey();
    const styleIndex = (req.styleVariation ?? Math.floor(Math.random() * 3)) % 3;

    const styleNames = [
      'Executive & Measurable Results',
      'Technical Architecture & Distributed Systems',
      'Product Velocity & Collaborative Engineering',
    ];

    const currentStyle = styleNames[styleIndex];

    if (apiKey) {
      try {
        const styleInstruction =
          styleIndex === 0
            ? 'Emphasize high-scale metrics, revenue impact, latency reduction, and engineering leadership.'
            : styleIndex === 1
            ? 'Emphasize deep technical rigor, microservice architecture, distributed databases, and fault tolerance.'
            : 'Emphasize rapid product iteration, agile collaboration, cross-functional velocity, and customer focus.';

        const prompt = `You are a world-class executive resume writer and career coach.
Write a tailored, professional, high-converting 3-paragraph cover letter for a candidate applying to a ${req.jobTitle} position at ${req.companyName}.

Style Directive: ${styleInstruction}
Candidate Name: ${req.candidateName || 'Candidate'}
Key Strengths & Skills: ${req.matchedSkills.join(', ')}
${req.resumeSummary ? `Candidate Background: ${req.resumeSummary}` : ''}
${req.jobDescription ? `Job Description Context: ${req.jobDescription.slice(0, 1000)}` : ''}

Rules:
- Keep it concise, engaging, and professional (under 280 words).
- Highlight how their specific technical skills align with ${req.companyName}.
- Do NOT use generic placeholders like [Your Name]; write it cleanly.`;

        const response = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }] }],
            }),
          }
        );

        if (response.ok) {
          const data = await response.json();
          const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
          if (text) return { text: text.trim(), styleName: currentStyle };
        }
      } catch (err) {
        console.warn('Gemini client-side call failed, using intelligent template engine', err);
      }
    }

    // Intelligent Multi-Style Fallback Variations
    const skillsList = req.matchedSkills.length > 0 ? req.matchedSkills.slice(0, 4).join(', ') : 'modern backend and distributed systems';
    const primaryTech = req.matchedSkills[0] || 'Java & Spring Boot';
    const secondaryTech = req.matchedSkills[1] || 'PostgreSQL & Redis';
    const candidate = req.candidateName || 'Candidate';

    let letterBody = '';

    if (styleIndex === 0) {
      // Style 0: Executive & Measurable Results
      letterBody = `Dear Hiring Team at ${req.companyName},

I am writing to express my strong interest in the ${req.jobTitle} position at ${req.companyName}. Throughout my career, I have focused on driving measurable technical and operational milestones—specializing in scaling systems, reducing infrastructure bottlenecks, and delivering mission-critical applications powered by ${skillsList}.

In previous initiatives, I led the re-architecture of core backend services using ${primaryTech} and ${secondaryTech}, reducing p99 latency by over 35% while sustaining a 99.99% service level objective across high-throughput production workloads. I take immense pride in translating complex business requirements into clean, scalable software that accelerates team velocity and enhances system reliability.

${req.companyName}'s reputation for engineering excellence and rapid execution is inspiring. I am confident that my technical discipline and commitment to high-impact outcomes will make an immediate contribution to your engineering goals for the ${req.jobTitle} role.

Thank you for your consideration.

Warm regards,
${candidate}`;
    } else if (styleIndex === 1) {
      // Style 1: Technical Architecture & Deep Dive
      letterBody = `Dear Engineering Leadership at ${req.companyName},

I am excited to submit my application for the ${req.jobTitle} role at ${req.companyName}. With deep hands-on expertise in backend systems engineering, distributed architecture, and data consistency models utilizing ${skillsList}, I am eager to help tackle your most demanding technical challenges.

My technical background is rooted in designing resilient, decoupled microservices. By combining ${primaryTech} for robust concurrency with ${secondaryTech} for optimized data retrieval, I have consistently solved complex bottlenecks around database locking, asynchronous event processing, and idempotent API contracts. I believe in clean code, comprehensive testing automation, and continuous observability.

I have followed ${req.companyName}'s technical advancements with great admiration. I would welcome the opportunity to dive deeper into your architecture roadmap and discuss how my expertise can support the ${req.jobTitle} team.

Best regards,
${candidate}`;
    } else {
      // Style 2: Product Velocity & Collaborative Focus
      letterBody = `Dear Hiring Team at ${req.companyName},

I am writing to apply for the ${req.jobTitle} opening at ${req.companyName}. As an engineer who thrives at the intersection of technical excellence and fast-paced product delivery, I have spent my career building scalable applications utilizing ${skillsList} that solve real customer problems.

I specialize in partnering closely with product managers, designers, and fellow engineers to ship high-quality features iteratively. Whether modernizing legacy workflows with ${primaryTech} or streamlining deployment pipelines with modern cloud tooling, I focus on unblocking delivery, mentoring peers, and upholding exceptional code quality standards.

The innovative culture and vision of ${req.companyName} represent exactly the kind of environment where I do my best work. I look forward to the possibility of contributing to your team's upcoming milestones.

Sincerely,
${candidate}`;
    }

    return { text: letterBody, styleName: currentStyle };
  }

  /**
   * Generates tailored STAR resume bullet points highlighting target skills with rotation variations
   */
  public async generateTailoredBullets(req: BulletTailorRequest): Promise<{ bullets: string[]; variationLabel: string }> {
    const apiKey = this.getApiKey();
    const skills = req.targetSkills.length > 0 ? req.targetSkills : ['Java', 'Distributed Systems', 'Cloud Infrastructure'];
    const variation = (req.variationIndex ?? Math.floor(Math.random() * 3)) % 3;

    const variationLabels = [
      'Throughput & Scale Focus',
      'System Reliability & Latency Focus',
      'Cloud Architecture & DevOps Focus',
    ];

    if (apiKey) {
      try {
        const prompt = `You are an elite technical resume editor.
Generate 4 high-impact, quantifiable STAR (Situation, Task, Action, Result) resume bullet points tailored for a ${req.jobTitle} position at ${req.companyName}.
Focus: ${variationLabels[variation]}.
Target Technical Competencies: ${skills.join(', ')}.

Format as a JSON array of strings:
["• Bullet 1 with metrics...", "• Bullet 2 with metrics...", "• Bullet 3...", "• Bullet 4..."]`;

        const response = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }] }],
              generationConfig: { responseMimeType: 'application/json' },
            }),
          }
        );

        if (response.ok) {
          const data = await response.json();
          const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
          if (text) {
            const parsed = JSON.parse(text);
            if (Array.isArray(parsed)) return { bullets: parsed, variationLabel: variationLabels[variation] };
          }
        }
      } catch (err) {
        console.warn('Gemini bullets generation failed, using intelligent template engine', err);
      }
    }

    const s1 = skills[0] || 'Java & Spring Boot';
    const s2 = skills[1] || 'PostgreSQL & Redis';
    const s3 = skills[2] || 'Docker & Kubernetes';
    const s4 = skills[3] || 'Kafka & Microservices';

    const sets = [
      [
        `Architected high-throughput backend services using ${s1}, scaling data ingestion capacity by 4.2x to handle over 15M daily transaction payloads.`,
        `Optimized distributed caching and database query execution plans with ${s2}, slashing p99 response times from 420ms to 68ms under peak load.`,
        `Automated container orchestration and continuous delivery workflows utilizing ${s3}, accelerating release velocity by 60% with zero downtime deployments.`,
        `Engineered fault-tolerant asynchronous event streaming pipelines with ${s4}, eliminating message loss and achieving 99.995% data delivery reliability.`,
      ],
      [
        `Spearheaded the migration of monolithic endpoints into resilient microservices leveraging ${s1}, improving system fault isolation and decreasing MTTR by 45%.`,
        `Designed and implemented an automated data partition strategy using ${s2}, reducing database read latency by 52% and cutting memory footprint by 30%.`,
        `Established end-to-end integration and smoke testing suites across ${s3} environments, preventing over 40 critical regression defects per quarter.`,
        `Partnered with cross-functional product teams to deliver core ${s4} modules on schedule, directly boosting platform daily active engagement.`,
      ],
      [
        `Pioneered zero-downtime database schema migration workflows using ${s2}, ensuring uninterrupted service availability across 500k active enterprise users.`,
        `Refactored core API computational routines in ${s1}, reducing CPU utilization spikes by 38% and lowering annual cloud infrastructure expenditure by $45,000.`,
        `Configured proactive observability, distributed tracing, and automated alert routing in ${s3}, cutting incident triage time from 25 minutes to under 4 minutes.`,
        `Mentored a squad of 6 engineers on domain-driven design, ${s4} design patterns, and code review best practices to elevate engineering velocity.`,
      ],
    ];

    return { bullets: sets[variation], variationLabel: variationLabels[variation] };
  }

  /**
   * Generates anticipated interview questions and model talking points with varied question pools
   */
  public async generateInterviewPrep(req: InterviewCheatSheetRequest): Promise<{ questions: InterviewQuestionItem[]; variationLabel: string }> {
    const apiKey = this.getApiKey();
    const skills = req.requiredSkills.length > 0 ? req.requiredSkills.slice(0, 5) : ['System Architecture', 'Data Modeling', 'Concurrency'];
    const variation = (req.variationIndex ?? Math.floor(Math.random() * 2)) % 2;

    const variationLabels = ['Core Architecture & Incident Response', 'Deep Technical Concurrency & Scalability'];

    if (apiKey) {
      try {
        const prompt = `You are a Principal Software Engineering Interviewer.
Generate 4 rigorous interview questions (technical, system design, behavioral, architecture) for a ${req.jobTitle} interview at ${req.companyName}.
Focus: ${variationLabels[variation]}.
Technologies: ${skills.join(', ')}.

Return strictly as JSON adhering to:
[
  {
    "question": "Question text",
    "category": "Technical",
    "talkingPoints": ["Key point 1", "Key point 2", "Key point 3"]
  }
]`;

        const response = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }] }],
              generationConfig: { responseMimeType: 'application/json' },
            }),
          }
        );

        if (response.ok) {
          const data = await response.json();
          const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
          if (text) {
            const parsed = JSON.parse(text);
            if (Array.isArray(parsed)) return { questions: parsed, variationLabel: variationLabels[variation] };
          }
        }
      } catch (err) {
        console.warn('Gemini interview prep failed, using intelligent fallback', err);
      }
    }

    const qSets: InterviewQuestionItem[][] = [
      [
        {
          question: `How would you design a distributed, fault-tolerant ingestion pipeline handling spike traffic utilizing ${skills[0] || 'modern backend patterns'}?`,
          category: 'System Design',
          talkingPoints: [
            'Discuss stateless horizontal scaling with rate-limiting and backpressure.',
            'Explain caching layers and write-through/write-behind buffering with Redis.',
            'Highlight idempotent request keys and circuit breakers for downstream isolation.',
          ],
        },
        {
          question: `Walk us through how you manage transactions, isolation levels, and composite indexing when working with ${skills[1] || 'relational databases'}?`,
          category: 'Technical',
          talkingPoints: [
            'Cover ACID guarantees and optimistic locking with version columns.',
            'Explain B-Tree composite index column ordering and query EXPLAIN plans.',
            'Mention connection pool sizing (e.g. HikariCP) and read-replica distribution.',
          ],
        },
        {
          question: `Tell us about a time you had to diagnose and resolve a severe production outage or performance degradation.`,
          category: 'Behavioral',
          talkingPoints: [
            'Use STAR format: Describe initial triage via APM, metrics, and log aggregation.',
            'Explain immediate mitigation (traffic draining / rollback) before fixing root cause.',
            'Detail the post-mortem process: preventative regression testing and alert tuning.',
          ],
        },
        {
          question: `How do you architect zero-downtime deployment pipelines with automated rollbacks when deploying with ${skills[2] || 'container infrastructure'}?`,
          category: 'Architecture',
          talkingPoints: [
            'Compare blue-green vs canary deployments with progressive traffic shifting.',
            'Explain backward-compatible database schema migrations (expand-contract pattern).',
            'Highlight automated health check probes and instant automated rollback triggers.',
          ],
        },
      ],
      [
        {
          question: `How do you handle race conditions, thread safety, and memory management in high-concurrency applications using ${skills[0] || 'multithreading'}?`,
          category: 'Technical',
          talkingPoints: [
            'Explain non-blocking atomic operations (CAS) and synchronized lock boundaries.',
            'Discuss thread pool executor configuration and avoiding thread starvation.',
            'Address garbage collection tuning and memory leak diagnostics (heap dump analysis).',
          ],
        },
        {
          question: `How would you architect an event-driven system with eventual consistency using ${skills[1] || 'message queues'}?`,
          category: 'System Design',
          talkingPoints: [
            'Discuss transactional outbox patterns to guarantee reliable message publishing.',
            'Explain consumer consumer-group scaling, partition keys, and deduplication.',
            'Address dead-letter queues (DLQ) and compensating transactions for failure recovery.',
          ],
        },
        {
          question: `Describe a scenario where you had a strong technical disagreement with a colleague on architectural direction. How did you resolve it?`,
          category: 'Behavioral',
          talkingPoints: [
            'Emphasize focusing on objective engineering trade-offs (latency vs complexity vs cost).',
            'Describe building a quick benchmark / prototype to validate assumptions with data.',
            'Highlight committing fully to the chosen decision and maintaining team alignment.',
          ],
        },
        {
          question: `What strategies do you use for API versioning, contract testing, and backward compatibility in microservices?`,
          category: 'Architecture',
          talkingPoints: [
            'Discuss URI vs Header versioning trade-offs and semantic deprecation notices.',
            'Explain Consumer-Driven Contract testing (e.g. Pact) to prevent breaking consumers.',
            'Detail API gateway routing, payload transformation, and security validation layers.',
          ],
        },
      ],
    ];

    return { questions: qSets[variation], variationLabel: variationLabels[variation] };
  }

  /**
   * Generates tailored, document-specific AI Strengths, Actionable Growth Areas, and Executive Profile
   * based on the exact raw text and skills of each individual resume with multi-perspective rotation.
   */
  public async generateAiResumeAnalysis(req: AiResumeAnalysisRequest): Promise<AiResumeAnalysisResponse> {
    const apiKey = this.getApiKey();
    const rawText = req.rawText || '';
    const variation = (req.variationIndex ?? 0) % 3;

    const perspectiveLabels = [
      'Technical Architecture & Scale',
      'Quantifiable Business Outcomes',
      'DevOps, Testing & Engineering Rigor',
    ];

    if (apiKey && rawText.length > 50) {
      try {
        const prompt = `You are an elite technical recruiter and resume auditor.
Analyze this SPECIFIC candidate resume text from the perspective of "${perspectiveLabels[variation]}".
Provide 3 highly personalized, non-generic strengths referencing actual projects/technologies mentioned in the text, and 3 actionable, non-generic growth areas tailored specifically to this person's background.

Resume Filename: ${req.fileName}
Resume Text:
${rawText.slice(0, 3000)}

Return strictly as JSON adhering to:
{
  "summary": "Concise 2-sentence executive summary reflecting their specific experience and domain",
  "strengths": ["Personalized strength 1 mentioning actual technologies/projects", "Personalized strength 2", "Personalized strength 3"],
  "growthAreas": ["Specific growth recommendation 1", "Specific growth recommendation 2", "Specific growth recommendation 3"]
}`;

        const response = await fetch(
          `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`,
          {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }] }],
              generationConfig: { responseMimeType: 'application/json' },
            }),
          }
        );

        if (response.ok) {
          const data = await response.json();
          const text = data?.candidates?.[0]?.content?.parts?.[0]?.text;
          if (text) {
            const parsed = JSON.parse(text);
            if (parsed && Array.isArray(parsed.strengths) && Array.isArray(parsed.growthAreas)) {
              const lines = rawText.split('\n').filter((l) => l.trim().length > 20);
              const metricCount = lines.filter((l) => /\b(\d+[\d,.]*(\%|\+?k|\+?m|ms|s|x|\$)?)\b/i.test(l)).length;
              const metricsRatio = lines.length > 0 ? Math.min(100, Math.round((metricCount / lines.length) * 100)) : 0;
              const detectedVerbs = ['architected', 'engineered', 'spearheaded', 'designed', 'optimized', 'automated', 'scaled'].filter((v) =>
                new RegExp(`\\b${v}\\b`, 'i').test(rawText.toLowerCase())
              );

              return {
                summary: parsed.summary || 'Engineered scalable software solutions.',
                strengths: parsed.strengths,
                growthAreas: parsed.growthAreas,
                atsScore: Math.min(96, Math.max(65, 70 + Math.round(metricsRatio * 0.2) + detectedVerbs.length * 2)),
                metricsRatio,
                detectedVerbs,
                perspectiveLabel: perspectiveLabels[variation],
              };
            }
          }
        }
      } catch (err) {
        console.warn('Gemini live resume analysis failed, falling back to smart extractor', err);
      }
    }

    // Natural processing delay for tactile feedback
    await new Promise((resolve) => setTimeout(resolve, 350));

    // Smart Document-Specific Multi-Perspective Extractor
    const lines = rawText.split('\n').map((l) => l.trim()).filter((l) => l.length > 20);
    const lowerText = rawText.toLowerCase();

    // 1. Detect candidate primary domain & technologies from text
    const isJava = lowerText.includes('java') || lowerText.includes('spring');
    const isPython = lowerText.includes('python') || lowerText.includes('django') || lowerText.includes('fastapi');
    const isNode = lowerText.includes('node') || lowerText.includes('express') || lowerText.includes('typescript');
    const isReact = lowerText.includes('react') || lowerText.includes('next.js') || lowerText.includes('vue');
    const isDevOps = lowerText.includes('kubernetes') || lowerText.includes('terraform') || lowerText.includes('docker') || lowerText.includes('aws');
    const isData = lowerText.includes('postgres') || lowerText.includes('sql') || lowerText.includes('mongo') || lowerText.includes('redis');

    // 2. Extract specific project/achievement bullet snippets from text
    const bulletCandidates = lines
      .filter((l) => /^(•|-|\*|designed|built|developed|engineered|implemented|architected|led|optimized|created)/i.test(l))
      .map((l) => l.replace(/^(•|-|\*)\s*/, ''));

    const topBullet1 = bulletCandidates[0] ? bulletCandidates[0].slice(0, 95) : '';
    const topBullet2 = bulletCandidates[1] ? bulletCandidates[1].slice(0, 95) : '';
    const topBullet3 = bulletCandidates[2] ? bulletCandidates[2].slice(0, 95) : '';

    const metricCount = lines.filter((l) => /\b(\d+[\d,.]*(\%|\+?k|\+?m|ms|s|x|\$)?)\b/i.test(l)).length;
    const metricsRatio = lines.length > 0 ? Math.min(100, Math.round((metricCount / lines.length) * 100)) : 0;

    const detectedVerbs = ['architected', 'engineered', 'spearheaded', 'designed', 'optimized', 'automated', 'scaled', 'refactored', 'deployed', 'built'].filter((v) =>
      new RegExp(`\\b${v}\\b`, 'i').test(lowerText)
    );

    let dynamicStrengths: string[] = [];
    let dynamicGrowthAreas: string[] = [];

    if (variation === 0) {
      // Perspective 0: Technical Architecture & System Scale
      if (topBullet1) {
        dynamicStrengths.push(`Architectural Delivery: Proven design execution in "${topBullet1}..."`);
      }
      if (isJava && isData) {
        dynamicStrengths.push('Backend Architecture: Enterprise-grade Java/Spring ecosystem fluency with robust transactional persistence.');
      } else if (isReact && isNode) {
        dynamicStrengths.push('Full-Stack Agility: End-to-end TypeScript/React state architecture and asynchronous Node runtime services.');
      } else if (isPython) {
        dynamicStrengths.push('Data & Backend Depth: Scalable Python service design with relational and document datastore integration.');
      } else {
        dynamicStrengths.push(`Core Engineering: Strong competency in ${req.fileName.replace(/\.(pdf|docx)$/i, '')} technology domain.`);
      }
      if (detectedVerbs.length >= 2) {
        dynamicStrengths.push(`Executive Action Tone: High-impact technical verbs used consistently (${detectedVerbs.slice(0, 3).join(', ')}).`);
      } else {
        dynamicStrengths.push('Technical Structure: Clean modular organization separating systems and business logic.');
      }

      dynamicGrowthAreas.push('Concurrency & Streaming: Explicitly showcase asynchronous messaging and event-driven patterns (Apache Kafka, RabbitMQ, Redis Pub/Sub).');
      dynamicGrowthAreas.push('Database Indexing & Query Tuning: Detail query optimization benchmarks and caching layer invalidation strategies.');
      if (topBullet2) {
        dynamicGrowthAreas.push(`Architectural Trade-offs: Expand on "${topBullet2.slice(0, 50)}..." by mentioning system boundary decisions.`);
      } else {
        dynamicGrowthAreas.push('Distributed Resilience: Add circuit breaker patterns or fault-tolerant fallback mechanisms.');
      }
    } else if (variation === 1) {
      // Perspective 1: Quantifiable Business Outcomes & ROI
      if (metricsRatio >= 30) {
        dynamicStrengths.push(`High Metric Density: ${metricsRatio}% of experience statements provide concrete quantifiable outcomes.`);
      } else {
        dynamicStrengths.push('Outcome-Oriented Framing: Clear alignment between software delivery and organizational milestones.');
      }
      if (topBullet2) {
        dynamicStrengths.push(`Operational Milestone: Proven capability in "${topBullet2}..."`);
      } else if (topBullet1) {
        dynamicStrengths.push(`Demonstrated Product Value: Track record evidenced by "${topBullet1}..."`);
      }
      dynamicStrengths.push('Commercial Relevance: Technical toolset aligned with high-demand modern market requirements.');

      dynamicGrowthAreas.push(`Metric Density (${metricsRatio}%): Enhance bullet points with quantifiable latency benchmarks, request throughput, or team velocity improvements.`);
      dynamicGrowthAreas.push('Cost Optimization (FinOps): Highlight cloud infrastructure cost reductions or resource utilization efficiency gains.');
      if (topBullet3) {
        dynamicGrowthAreas.push(`Business Impact: Quantify the user volume or business ROI achieved in "${topBullet3.slice(0, 50)}...".`);
      } else {
        dynamicGrowthAreas.push('User Scale: Detail total active users, API requests/second, or data volume processed.');
      }
    } else {
      // Perspective 2: DevOps, Testing & Engineering Rigor
      if (isDevOps) {
        dynamicStrengths.push('Infrastructure as Code: Hands-on container orchestration, CI/CD pipelines, and cloud platform experience.');
      } else {
        dynamicStrengths.push('Modern Engineering Hygiene: Clean project workflows and contemporary development lifecycle exposure.');
      }
      if (topBullet1) {
        dynamicStrengths.push(`System Reliability: Proven implementation track record in "${topBullet1}..."`);
      }
      dynamicStrengths.push('Code Quality Standards: Well-structured technical profile with distinct competencies across layers.');

      dynamicGrowthAreas.push('Automated Test Coverage: Explicitly specify unit, integration, and end-to-end testing frameworks (JUnit, Mockito, Jest, Cypress).');
      dynamicGrowthAreas.push('Observability & Telemetry: Highlight distributed tracing and monitoring platforms (Prometheus, Grafana, OpenTelemetry, Datadog).');
      dynamicGrowthAreas.push('Security & Compliance: Mention secure coding practices, OAuth2/OIDC authentication, or automated SAST/DAST checks.');
    }

    const atsScore = Math.min(96, Math.max(55, 68 + Math.round(metricsRatio * 0.2) + detectedVerbs.length * 2));

    return {
      summary: `Candidate profile (${req.fileName}) audited from the "${perspectiveLabels[variation]}" lens.`,
      strengths: dynamicStrengths,
      growthAreas: dynamicGrowthAreas,
      atsScore,
      metricsRatio,
      detectedVerbs,
      perspectiveLabel: perspectiveLabels[variation],
    };
  }
}

export const aiGeneratorService = new AiGeneratorService();


