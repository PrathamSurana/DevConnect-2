package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectIntegrationTests {

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;
    private Long javaSkillId;
    private Long springSkillId;
    private Long reactSkillId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        projectRepository.deleteAll();
        developerRepository.deleteAll();

        List<Skill> skills = skillRepository.findAll();
        javaSkillId = skills.stream().filter(s -> s.getName().equals("Java")).findFirst().orElseThrow().getId();
        springSkillId = skills.stream().filter(s -> s.getName().equals("Spring Boot")).findFirst().orElseThrow().getId();
        reactSkillId = skills.stream().filter(s -> s.getName().equals("React")).findFirst().orElseThrow().getId();
    }

    @Test
    void developerModuleEndToEndFlow() throws Exception {
        String createPayload = """
                {
                  "name": "Alice Johnson",
                  "email": "alice@example.com",
                  "phoneNumber": "+919876543210",
                  "bio": "Backend engineer specializing in Java",
                  "githubUrl": "https://github.com/alice",
                  "linkedInUrl": "https://linkedin.com/in/alice",
                  "yearsOfExperience": 4.5,
                  "skillIds": [%d, %d]
                }
                """.formatted(javaSkillId, springSkillId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.5))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        Long aliceId = extractId(createResult.getResponse().getContentAsString());

        // Duplicate email/phone conflict -> 409
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isConflict());

        // List all & get by ID
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/999999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH) -> untouched fields remain unchanged
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": "Staff Backend Engineer"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Staff Backend Engineer"))
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.yearsOfExperience").value(4.5))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")));

        // Full update (PUT) -> replaces all fields, clears omitted optional fields
        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice J. Updated",
                                  "email": "alice.updated@example.com",
                                  "phoneNumber": "+919876543211",
                                  "bio": "Principal Engineer",
                                  "yearsOfExperience": 6.0,
                                  "skillIds": [%d]
                                }
                                """.formatted(reactSkillId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice J. Updated"))
                .andExpect(jsonPath("$.githubUrl").doesNotExist())
                .andExpect(jsonPath("$.skills", contains("React")));

        // Skill search: matching vs non-matching
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void projectModuleEndToEndFlow() throws Exception {
        Long ownerId = createDeveloper("Owner Dev", "owner@example.com", "+919111111111");
        Long memberId = createDeveloper("Member Dev", "member@example.com", "+919222222222");

        String createProjectPayload = """
                {
                  "projectTitle": "DevConnect Platform",
                  "description": "Developer collaboration backend",
                  "ownerId": %d,
                  "githubUrl": "https://github.com/org/devconnect",
                  "techStackIds": [%d, %d],
                  "members": [
                    { "developerId": %d, "role": "CONTRIBUTOR" }
                  ]
                }
                """.formatted(ownerId, javaSkillId, springSkillId, memberId);

        MvcResult projectRes = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.owner.name").value("Owner Dev"))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(memberId))
                .andExpect(jsonPath("$.members[0].role").value("CONTRIBUTOR"))
                .andReturn();

        Long projectId = extractId(projectRes.getResponse().getContentAsString());

        // Duplicate project title for same owner -> 409
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isConflict());

        // List all & get by ID
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/projects/999999"))
                .andExpect(status().isNotFound());

        // Projects by developer ID (both owner and enrolled member without duplicates)
        mockMvc.perform(get("/api/v1/projects/developers/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developers/999999"))
                .andExpect(status().isNotFound());

        // Partial update (PATCH) -> untouched fields remain unchanged
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Updated description only"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Updated description only"))
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Platform"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.techStack", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.members", hasSize(1)));

        // Full update (PUT) -> replaces all fields
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect v2",
                                  "description": "Rebuilt frontend",
                                  "ownerId": %d,
                                  "techStackIds": [%d],
                                  "members": []
                                }
                                """.formatted(ownerId, reactSkillId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(projectId))
                .andExpect(jsonPath("$.projectTitle").value("DevConnect v2"))
                .andExpect(jsonPath("$.githubUrl").doesNotExist())
                .andExpect(jsonPath("$.techStack", contains("React")))
                .andExpect(jsonPath("$.members", hasSize(0)));

        // Skill search: matching vs non-matching
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "React"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Go"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private Long createDeveloper(String name, String email, String phone) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "email": "%s",
                  "phoneNumber": "%s",
                  "bio": "Test developer",
                  "yearsOfExperience": 2.0,
                  "skillIds": [%d]
                }
                """.formatted(name, email, phone, javaSkillId);

        MvcResult res = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(res.getResponse().getContentAsString());
    }

    private Long extractId(String json) {
        Matcher matcher = ID_PATTERN.matcher(json);
        if (matcher.find()) {
            return Long.parseLong(matcher.group(1));
        }
        throw new IllegalStateException("Could not find id in JSON: " + json);
    }
}
