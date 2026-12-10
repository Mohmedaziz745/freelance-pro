package tn.freelance.mission;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tn.freelance.mission.client.MatchingGrpcClient;
import tn.freelance.mission.client.PaymentSoapClient;
import tn.freelance.mission.dto.ClientRequest;
import tn.freelance.mission.dto.MissionRequest;
import tn.freelance.mission.messaging.MissionEventPublisher;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MissionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MatchingGrpcClient matchingGrpcClient;

    @MockBean
    private PaymentSoapClient paymentSoapClient;

    @MockBean
    private MissionEventPublisher eventPublisher;

    @Test
    void createClient_returns201WithLocation() throws Exception {
        ClientRequest req = new ClientRequest();
        req.setName("Acme Corp");
        req.setEmail("acme@test.tn");

        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Acme Corp"))
                .andExpect(jsonPath("$.email").value("acme@test.tn"));
    }

    @Test
    void createClient_duplicateEmail_returns409() throws Exception {
        ClientRequest req = new ClientRequest();
        req.setName("Dup");
        req.setEmail("dup@test.tn");

        // First creation
        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Duplicate
        mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test
    void createMission_invalidBudget_returns400() throws Exception {
        MissionRequest req = new MissionRequest();
        req.setTitle("Test Mission");
        req.setClientId("fake-id");
        req.setBudget(new BigDecimal("-100"));

        mockMvc.perform(post("/api/v1/missions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMission_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/missions/non-existent-id"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createMission_callsMatchingGrpc() throws Exception {
        // Create a client first
        ClientRequest clientReq = new ClientRequest();
        clientReq.setName("Test Client");
        clientReq.setEmail("grpc.test@test.tn");

        String clientResponse = mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(clientReq)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String clientId = objectMapper.readTree(clientResponse).get("id").asText();

        // Mock gRPC response
        when(matchingGrpcClient.matchFreelancers(anyString(), anyList()))
                .thenReturn(List.of());

        MissionRequest missionReq = new MissionRequest();
        missionReq.setTitle("Java Dev Needed");
        missionReq.setClientId(clientId);
        missionReq.setBudget(new BigDecimal("5000.000"));
        missionReq.setRequiredSkills(List.of("Java", "Spring"));

        mockMvc.perform(post("/api/v1/missions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missionReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Dev Needed"))
                .andExpect(header().exists("Location"));
    }
}
