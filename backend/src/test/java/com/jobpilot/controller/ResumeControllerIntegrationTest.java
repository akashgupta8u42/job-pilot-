package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ResumeControllerIntegrationTest extends AbstractIntegrationTest {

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

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void setUp() {
        resumeRepository.deleteAll();
        userRepository.deleteAll();

        userA = userRepository.save(User.builder()
                .email("user.a@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("A")
                .role(Role.ROLE_USER)
                .build());

        userB = userRepository.save(User.builder()
                .email("user.b@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("B")
                .role(Role.ROLE_USER)
                .build());

        tokenA = jwtTokenProvider.generateAccessToken(userA.getId(), userA.getEmail(), userA.getRole().name());
        tokenB = jwtTokenProvider.generateAccessToken(userB.getId(), userB.getEmail(), userB.getRole().name());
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

    private byte[] createDocxBytes(String text) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (XWPFDocument doc = new XWPFDocument()) {
            XWPFParagraph p = doc.createParagraph();
            XWPFRun r = p.createRun();
            r.setText(text);
            doc.write(baos);
        }
        return baos.toByteArray();
    }

    @Test
    @DisplayName("POST /api/v1/resumes/upload with PDF should extract text and persist resume")
    void shouldUploadPdfResumeSuccessfully() throws Exception {
        byte[] pdfBytes = createPdfBytes("Alex Rivera - Senior Java Developer with Spring Boot experience");
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "Alex_Resume.pdf",
                "application/pdf",
                pdfBytes
        );

        MvcResult result = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.fileName").value("Alex_Resume.pdf"))
                .andExpect(jsonPath("$.fileType").value("application/pdf"))
                .andExpect(jsonPath("$.isPrimary").value(true))
                .andReturn();

        ResumeResponse response = objectMapper.readValue(result.getResponse().getContentAsString(), ResumeResponse.class);
        assertThat(resumeRepository.findById(response.id())).isPresent();
    }

    @Test
    @DisplayName("POST /api/v1/resumes/upload with DOCX should extract text")
    void shouldUploadDocxResumeSuccessfully() throws Exception {
        byte[] docxBytes = createDocxBytes("Jane Doe - React and TypeScript Developer");
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "Jane_Resume.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes
        );

        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("Jane_Resume.docx"))
                .andExpect(jsonPath("$.fileType").value("application/docx"));
    }

    @Test
    @DisplayName("POST /api/v1/resumes/upload with tampered file should return 400 Bad Request")
    void shouldRejectTamperedUpload() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fake.pdf",
                "application/pdf",
                "Plain text pretending to be PDF".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("File content does not match standard PDF header format"));
    }

    @Test
    @DisplayName("POST /api/v1/resumes/upload without auth token should return 401 Unauthorized")
    void shouldRejectUnauthenticatedUpload() throws Exception {
        byte[] pdfBytes = createPdfBytes("Sample content");
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart("/api/v1/resumes/upload").file(file))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/v1/resumes should return user's resumes with pagination")
    void shouldListUserResumes() throws Exception {
        byte[] pdfBytes = createPdfBytes("Resume text");
        MockMultipartFile file = new MockMultipartFile("file", "my_resume.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/resumes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].fileName").value("my_resume.pdf"));
    }

    @Test
    @DisplayName("GET /api/v1/resumes/{id} should return detail and enforce user isolation")
    void shouldGetResumeDetailAndEnforceIsolation() throws Exception {
        byte[] pdfBytes = createPdfBytes("User A secret resume content");
        MockMultipartFile file = new MockMultipartFile("file", "user_a.pdf", "application/pdf", pdfBytes);

        MvcResult result = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse resume = objectMapper.readValue(result.getResponse().getContentAsString(), ResumeResponse.class);

        // User A accesses their own resume -> 200 OK
        mockMvc.perform(get("/api/v1/resumes/" + resume.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rawText").value("User A secret resume content"));

        // User B attempts to access User A's resume -> 404 Not Found (Data Isolation)
        mockMvc.perform(get("/api/v1/resumes/" + resume.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET /api/v1/resumes/{id}/download should stream file and enforce isolation")
    void shouldDownloadResumeAndEnforceIsolation() throws Exception {
        byte[] pdfBytes = createPdfBytes("Downloadable PDF content");
        MockMultipartFile file = new MockMultipartFile("file", "download.pdf", "application/pdf", pdfBytes);

        MvcResult result = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse resume = objectMapper.readValue(result.getResponse().getContentAsString(), ResumeResponse.class);

        // User A downloads their own resume -> 200 OK
        mockMvc.perform(get("/api/v1/resumes/" + resume.id() + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"download.pdf\""));

        // User B attempts to download User A's resume -> 404 Not Found
        mockMvc.perform(get("/api/v1/resumes/" + resume.id() + "/download")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PATCH /api/v1/resumes/{id}/primary should toggle primary status")
    void shouldTogglePrimaryResume() throws Exception {
        byte[] pdf1 = createPdfBytes("Resume 1");
        byte[] pdf2 = createPdfBytes("Resume 2");

        MvcResult res1 = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(new MockMultipartFile("file", "res1.pdf", "application/pdf", pdf1))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult res2 = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(new MockMultipartFile("file", "res2.pdf", "application/pdf", pdf2))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse r1 = objectMapper.readValue(res1.getResponse().getContentAsString(), ResumeResponse.class);
        ResumeResponse r2 = objectMapper.readValue(res2.getResponse().getContentAsString(), ResumeResponse.class);

        assertThat(r1.isPrimary()).isTrue();
        assertThat(r2.isPrimary()).isFalse();

        // Make r2 primary
        mockMvc.perform(patch("/api/v1/resumes/" + r2.id() + "/primary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPrimary").value(true));

        // Verify r1 is no longer primary
        mockMvc.perform(get("/api/v1/resumes/" + r1.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isPrimary").value(false));
    }

    @Test
    @DisplayName("DELETE /api/v1/resumes/{id} should delete resume and enforce isolation")
    void shouldDeleteResumeAndEnforceIsolation() throws Exception {
        byte[] pdfBytes = createPdfBytes("To be deleted");
        MockMultipartFile file = new MockMultipartFile("file", "delete.pdf", "application/pdf", pdfBytes);

        MvcResult result = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse resume = objectMapper.readValue(result.getResponse().getContentAsString(), ResumeResponse.class);

        // User B cannot delete User A's resume
        mockMvc.perform(delete("/api/v1/resumes/" + resume.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // User A deletes their resume
        mockMvc.perform(delete("/api/v1/resumes/" + resume.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        assertThat(resumeRepository.findById(resume.id())).isEmpty();
    }

    @Test
    @DisplayName("POST /api/v1/resumes/{id}/reanalyze should reanalyze stored resume")
    void shouldReanalyzeResume() throws Exception {
        byte[] pdfBytes = createPdfBytes("Resume to reanalyze");
        MockMultipartFile file = new MockMultipartFile("file", "reanalyze.pdf", "application/pdf", pdfBytes);

        MvcResult result = mockMvc.perform(multipart("/api/v1/resumes/upload")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn();

        ResumeResponse resume = objectMapper.readValue(result.getResponse().getContentAsString(), ResumeResponse.class);

        mockMvc.perform(post("/api/v1/resumes/" + resume.id() + "/reanalyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rawText").value("Resume to reanalyze"));
    }
}
