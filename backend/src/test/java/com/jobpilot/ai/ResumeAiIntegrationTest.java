package com.jobpilot.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.resume.ResumeDetailResponse;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import com.jobpilot.util.HashUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ResumeAiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private User user;
    private String token;

    @BeforeEach
    void setUp() {
        resumeRepository.deleteAll();
        userRepository.deleteAll();

        user = userRepository.save(User.builder()
                .email("ai.tester@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("AI")
                .lastName("Tester")
                .role(Role.ROLE_USER)
                .build());

        token = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
    }

    private byte[] createPdfBytes(String text) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText(text);
                stream.endText();
            }
            doc.save(baos);
        }
        return baos.toByteArray();
    }

    @Test
    @DisplayName("Should extract text, perform Mock AI analysis, populate Redis cache, and persist parsedData")
    void shouldUploadAndPerformAiAnalysisAndCacheInRedis() throws Exception {
        String resumeText = "Alex Rivera - Java & Spring Boot Developer with Docker and PostgreSQL experience.";
        byte[] pdfBytes = createPdfBytes(resumeText);
        MockMultipartFile file = new MockMultipartFile("file", "alex_ai_resume.pdf", "application/pdf", pdfBytes);

        // 1. Upload resume
        MvcResult uploadResult = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse uploadResponse = objectMapper.readValue(uploadResult.getResponse().getContentAsString(), ResumeResponse.class);

        // 2. Query detailed resume and verify parsedData JSON structure
        MvcResult detailResult = mockMvc.perform(get("/api/v1/resumes/" + uploadResponse.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parsedData").isNotEmpty())
                .andReturn();

        ResumeDetailResponse detailResponse = objectMapper.readValue(detailResult.getResponse().getContentAsString(), ResumeDetailResponse.class);
        JsonNode parsedJson = objectMapper.readTree(detailResponse.parsedData());

        assertThat(parsedJson.has("summary")).isTrue();
        assertThat(parsedJson.has("skills")).isTrue();
        assertThat(parsedJson.path("skills").path("languages").toString()).contains("Java");
        assertThat(parsedJson.path("skills").path("frameworks").toString()).contains("Spring Boot");
        assertThat(parsedJson.path("skills").path("databases").toString()).contains("PostgreSQL");
        assertThat(parsedJson.path("skills").path("toolsAndCloud").toString()).contains("Docker");

        // 3. Verify Redis cache contains key with SHA-256 hash
        String textHash = HashUtils.sha256Hex(detailResponse.rawText());
        String cacheKey = AiResumeAnalysisService.CACHE_KEY_PREFIX + textHash;
        String cachedValue = redisTemplate.opsForValue().get(cacheKey);

        assertThat(cachedValue).isNotNull();
        assertThat(cachedValue).contains("Spring Boot");

        // 4. Reanalyze resume
        mockMvc.perform(post("/api/v1/resumes/" + uploadResponse.id() + "/reanalyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parsedData").isNotEmpty());
    }
}
