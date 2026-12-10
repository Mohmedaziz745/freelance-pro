package tn.freelance.matching.grpc;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import tn.freelance.matching.model.Freelancer;
import tn.freelance.matching.repository.FreelancerRepository;
import tn.freelance.matching.service.ScoringService;
import tn.freelance.matching.v1.*;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class MatchingGrpcService extends MatchingServiceGrpc.MatchingServiceImplBase {

    private final FreelancerRepository freelancerRepository;
    private final ScoringService scoringService;

    // ── RegisterFreelancer (unary) ────────────────────────────────────────────

    @Override
    public void registerFreelancer(RegisterFreelancerRequest request,
                                   StreamObserver<RegisterFreelancerResponse> responseObserver) {
        log.info("[gRPC] RegisterFreelancer name={}", request.getName());

        if (request.getName().isBlank() || request.getEmail().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("Name and email are required")
                    .asRuntimeException());
            return;
        }

        if (freelancerRepository.existsByEmail(request.getEmail())) {
            responseObserver.onError(Status.ALREADY_EXISTS
                    .withDescription("Freelancer with email " + request.getEmail() + " already exists")
                    .asRuntimeException());
            return;
        }

        Freelancer f = Freelancer.builder()
                .name(request.getName())
                .email(request.getEmail())
                .skills(String.join(",", request.getSkillsList()))
                .build();

        f = freelancerRepository.save(f);
        log.info("[gRPC] Freelancer registered id={}", f.getId());

        responseObserver.onNext(RegisterFreelancerResponse.newBuilder()
                .setFreelancerId(f.getId())
                .setMessage("Freelancer registered successfully")
                .build());
        responseObserver.onCompleted();
    }

    // ── GetFreelancer (unary) ─────────────────────────────────────────────────

    @Override
    public void getFreelancer(GetFreelancerRequest request,
                              StreamObserver<GetFreelancerResponse> responseObserver) {
        log.info("[gRPC] GetFreelancer id={}", request.getFreelancerId());

        Freelancer f = freelancerRepository.findById(request.getFreelancerId())
                .orElse(null);

        if (f == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Freelancer not found: " + request.getFreelancerId())
                    .asRuntimeException());
            return;
        }

        responseObserver.onNext(GetFreelancerResponse.newBuilder()
                .setFreelancerId(f.getId())
                .setName(f.getName())
                .setEmail(f.getEmail())
                .addAllSkills(f.getSkillList())
                .setAverageRating(f.getAverageRating())
                .build());
        responseObserver.onCompleted();
    }

    // ── MatchFreelancers (unary) ──────────────────────────────────────────────

    @Override
    public void matchFreelancers(MatchRequest request,
                                 StreamObserver<MatchResponse> responseObserver) {
        log.info("[gRPC] MatchFreelancers missionId={} skills={}", request.getMissionId(),
                request.getRequiredSkillsList());

        if (request.getMissionId().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("missionId is required")
                    .asRuntimeException());
            return;
        }

        int limit = request.getMaxResults() > 0 ? request.getMaxResults() : 5;
        List<Freelancer> all = freelancerRepository.findAll();

        List<FreelancerScore> ranked = all.stream()
                .map(f -> buildScore(f, request.getRequiredSkillsList()))
                .sorted(Comparator.comparingDouble(FreelancerScore::getScore).reversed())
                .limit(limit)
                .toList();

        responseObserver.onNext(MatchResponse.newBuilder()
                .setMissionId(request.getMissionId())
                .addAllResults(ranked)
                .build());
        responseObserver.onCompleted();
    }

    // ── StreamMatches (server streaming) ─────────────────────────────────────

    @Override
    public void streamMatches(MatchRequest request,
                              StreamObserver<MatchResult> responseObserver) {
        log.info("[gRPC stream] StreamMatches missionId={}", request.getMissionId());

        if (request.getMissionId().isBlank()) {
            responseObserver.onError(Status.INVALID_ARGUMENT
                    .withDescription("missionId is required")
                    .asRuntimeException());
            return;
        }

        List<Freelancer> all = freelancerRepository.findAll();
        AtomicInteger rank = new AtomicInteger(1);

        all.stream()
                .map(f -> buildScore(f, request.getRequiredSkillsList()))
                .sorted(Comparator.comparingDouble(FreelancerScore::getScore).reversed())
                .limit(10)
                .forEach(fs -> {
                    try {
                        // Simulate incremental computation delay (acceptable for demo)
                        Thread.sleep(50);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                    responseObserver.onNext(MatchResult.newBuilder()
                            .setRank(rank.getAndIncrement())
                            .setFreelancer(fs)
                            .build());
                });

        responseObserver.onCompleted();
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private FreelancerScore buildScore(Freelancer f, List<String> requiredSkills) {
        double score = scoringService.computeScore(f, requiredSkills);
        return FreelancerScore.newBuilder()
                .setFreelancerId(f.getId())
                .setName(f.getName())
                .setEmail(f.getEmail())
                .addAllSkills(f.getSkillList())
                .setScore(score)
                .setAverageRating(f.getAverageRating())
                .build();
    }
}
