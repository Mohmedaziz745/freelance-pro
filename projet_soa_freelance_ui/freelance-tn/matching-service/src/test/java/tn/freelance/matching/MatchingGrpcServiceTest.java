package tn.freelance.matching;

import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.testing.GrpcCleanupRule;
import org.junit.Rule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tn.freelance.matching.grpc.MatchingGrpcService;
import tn.freelance.matching.v1.*;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class MatchingGrpcServiceTest {

    @Autowired
    private MatchingGrpcService matchingGrpcService;

    private MatchingServiceGrpc.MatchingServiceBlockingStub stub;

    @BeforeEach
    void setUp() throws Exception {
        String serverName = InProcessServerBuilder.generateName();

        InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(matchingGrpcService)
                .build()
                .start();

        ManagedChannel channel = InProcessChannelBuilder.forName(serverName)
                .directExecutor()
                .build();

        stub = MatchingServiceGrpc.newBlockingStub(channel);
    }

    @Test
    void registerFreelancer_validRequest_returnsId() {
        RegisterFreelancerRequest req = RegisterFreelancerRequest.newBuilder()
                .setName("Test Freelancer")
                .setEmail("test.grpc@matching.tn")
                .addAllSkills(List.of("Java", "Spring"))
                .build();

        RegisterFreelancerResponse resp = stub.registerFreelancer(req);

        assertThat(resp.getFreelancerId()).isNotBlank();
        assertThat(resp.getMessage()).contains("successfully");
    }

    @Test
    void registerFreelancer_duplicateEmail_returnsAlreadyExists() {
        String email = "duplicate.grpc@matching.tn";
        RegisterFreelancerRequest req = RegisterFreelancerRequest.newBuilder()
                .setName("Dup Freelancer")
                .setEmail(email)
                .addSkills("Java")
                .build();

        stub.registerFreelancer(req); // first registration OK

        assertThatThrownBy(() -> stub.registerFreelancer(req))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> assertThat(((StatusRuntimeException) ex).getStatus().getCode())
                        .isEqualTo(Status.ALREADY_EXISTS.getCode()));
    }

    @Test
    void matchFreelancers_emptyMissionId_returnsInvalidArgument() {
        MatchRequest req = MatchRequest.newBuilder()
                .setMissionId("")
                .addAllRequiredSkills(List.of("Java"))
                .build();

        assertThatThrownBy(() -> stub.matchFreelancers(req))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> assertThat(((StatusRuntimeException) ex).getStatus().getCode())
                        .isEqualTo(Status.INVALID_ARGUMENT.getCode()));
    }

    @Test
    void matchFreelancers_withRegisteredFreelancer_returnsResults() {
        // Register a freelancer first
        stub.registerFreelancer(RegisterFreelancerRequest.newBuilder()
                .setName("Java Expert")
                .setEmail("java.expert@matching.tn")
                .addAllSkills(List.of("Java", "Spring", "Docker"))
                .build());

        MatchRequest req = MatchRequest.newBuilder()
                .setMissionId("mission-test-001")
                .addAllRequiredSkills(List.of("Java", "Spring"))
                .setMaxResults(5)
                .build();

        MatchResponse response = stub.matchFreelancers(req);

        assertThat(response.getMissionId()).isEqualTo("mission-test-001");
        assertThat(response.getResultsList()).isNotEmpty();
    }
}
