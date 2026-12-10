package tn.freelance.mission.client;

import io.github.resilience4j.retry.annotation.Retry;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.freelance.matching.v1.*;
import tn.freelance.mission.dto.FreelancerMatchDto;
import tn.freelance.mission.dto.FreelancerResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class MatchingGrpcClient {

    @GrpcClient("matching-service")
    private MatchingServiceGrpc.MatchingServiceBlockingStub matchingStub;

    @Value("${grpc.deadline-seconds:2}")
    private long deadlineSeconds;

    /**
     * Unary RPC – calls matching-service to get top freelancers for a mission.
     * Retried up to 3 times with exponential backoff (Resilience4j).
     * Fallback: returns empty list so mission is saved with PENDING match status.
     */
    @Retry(name = "matching-grpc", fallbackMethod = "matchFreelancersFallback")
    public List<FreelancerMatchDto> matchFreelancers(String missionId, List<String> requiredSkills) {
        log.info("[gRPC] Calling MatchFreelancers for mission={}", missionId);

        MatchRequest request = MatchRequest.newBuilder()
                .setMissionId(missionId)
                .addAllRequiredSkills(requiredSkills)
                .setMaxResults(5)
                .build();

        MatchResponse response = matchingStub
                .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                .matchFreelancers(request);

        return response.getResultsList().stream()
                .map(this::toDto)
                .toList();
    }

    /** Fallback: logs the error, returns empty list – mission saved with PENDING */
    public List<FreelancerMatchDto> matchFreelancersFallback(
            String missionId, List<String> requiredSkills, Exception ex) {
        log.warn("[gRPC] MatchFreelancers failed for mission={}, reason={}. Using fallback.",
                missionId, ex.getMessage());
        return Collections.emptyList();
    }

    /** Server-streaming RPC – streams matched freelancers one by one */
    public List<FreelancerMatchDto> streamMatches(String missionId, List<String> requiredSkills) {
        log.info("[gRPC] Calling StreamMatches for mission={}", missionId);

        MatchRequest request = MatchRequest.newBuilder()
                .setMissionId(missionId)
                .addAllRequiredSkills(requiredSkills)
                .build();

        List<FreelancerMatchDto> results = new ArrayList<>();
        matchingStub
                .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                .streamMatches(request)
                .forEachRemaining(r -> {
                    log.debug("[gRPC stream] Received rank={}", r.getRank());
                    results.add(toDto(r.getFreelancer()));
                });

        return results;
    }

    /** Register a new freelancer via gRPC – called by mission-service facade */
    @Retry(name = "matching-grpc", fallbackMethod = "registerFreelancerFallback")
    public FreelancerResponse registerFreelancer(String name, String email, List<String> skills) {
        log.info("[gRPC] RegisterFreelancer name={}", name);

        RegisterFreelancerRequest req = RegisterFreelancerRequest.newBuilder()
                .setName(name)
                .setEmail(email)
                .addAllSkills(skills)
                .build();

        RegisterFreelancerResponse resp = matchingStub
                .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                .registerFreelancer(req);

        return FreelancerResponse.builder()
                .freelancerId(resp.getFreelancerId())
                .name(name)
                .email(email)
                .skills(skills)
                .message(resp.getMessage())
                .build();
    }

    public FreelancerResponse registerFreelancerFallback(
            String name, String email, List<String> skills, Exception ex) {
        log.error("[gRPC] RegisterFreelancer failed: {}", ex.getMessage());
        throw new tn.freelance.mission.exception.ServiceUnavailableException(
                "Matching service unavailable: " + ex.getMessage(), ex);
    }

    /** Get freelancer by ID */
    public FreelancerResponse getFreelancer(String freelancerId) {
        GetFreelancerRequest req = GetFreelancerRequest.newBuilder()
                .setFreelancerId(freelancerId)
                .build();

        GetFreelancerResponse resp = matchingStub
                .withDeadlineAfter(deadlineSeconds, TimeUnit.SECONDS)
                .getFreelancer(req);

        return FreelancerResponse.builder()
                .freelancerId(resp.getFreelancerId())
                .name(resp.getName())
                .email(resp.getEmail())
                .skills(resp.getSkillsList())
                .averageRating(resp.getAverageRating())
                .build();
    }

    private FreelancerMatchDto toDto(FreelancerScore fs) {
        return FreelancerMatchDto.builder()
                .freelancerId(fs.getFreelancerId())
                .name(fs.getName())
                .email(fs.getEmail())
                .skills(fs.getSkillsList())
                .score(fs.getScore())
                .averageRating(fs.getAverageRating())
                .build();
    }
}
