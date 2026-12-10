package tn.freelance.mission.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.freelance.mission.client.MatchingGrpcClient;
import tn.freelance.mission.client.PaymentSoapClient;
import tn.freelance.mission.dto.*;
import tn.freelance.mission.exception.ConflictException;
import tn.freelance.mission.exception.ResourceNotFoundException;
import tn.freelance.mission.messaging.MissionCreatedEvent;
import tn.freelance.mission.messaging.MissionEventPublisher;
import tn.freelance.mission.model.Mission;
import tn.freelance.mission.model.Mission.MatchStatus;
import tn.freelance.mission.model.Proposition;
import tn.freelance.mission.repository.ClientRepository;
import tn.freelance.mission.repository.MissionRepository;
import tn.freelance.mission.repository.PropositionRepository;
import tn.freelance.payment.wsdl.InitiatePaymentResponse;
import tn.freelance.payment.wsdl.PaymentStatusType;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class MissionService {

    private final MissionRepository missionRepository;
    private final ClientRepository clientRepository;
    private final PropositionRepository propositionRepository;
    private final MatchingGrpcClient matchingGrpcClient;
    private final PaymentSoapClient paymentSoapClient;
    private final MissionEventPublisher eventPublisher;

    @Transactional
    public MissionResponse createMission(MissionRequest request) {
        var client = clientRepository.findById(request.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException("Client not found: " + request.getClientId()));

        String skills = request.getRequiredSkills() != null
                ? String.join(",", request.getRequiredSkills()) : "";

        Mission mission = Mission.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .budget(request.getBudget())
                .requiredSkills(skills)
                .client(client)
                .build();

        mission = missionRepository.save(mission);

        // ── Inter-service call 1: gRPC → matching-service ──────────────────
        List<FreelancerMatchDto> suggestions = Collections.emptyList();
        if (request.getRequiredSkills() != null && !request.getRequiredSkills().isEmpty()) {
            suggestions = matchingGrpcClient.matchFreelancers(mission.getId(), request.getRequiredSkills());
            mission.setMatchStatus(suggestions.isEmpty() ? MatchStatus.PENDING : MatchStatus.MATCHED);
            missionRepository.save(mission);
        }

        // ── Bonus: publish RabbitMQ event ───────────────────────────────────
        eventPublisher.publishMissionCreated(MissionCreatedEvent.builder()
                .missionId(mission.getId())
                .title(mission.getTitle())
                .clientId(client.getId())
                .budget(mission.getBudget())
                .requiredSkills(request.getRequiredSkills())
                .createdAt(Instant.now())
                .build());

        return toResponse(mission, suggestions);
    }

    public List<MissionResponse> findAll() {
        return missionRepository.findAll().stream()
                .map(m -> toResponse(m, Collections.emptyList()))
                .toList();
    }

    public MissionResponse findById(String id) {
        Mission m = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission not found: " + id));
        return toResponse(m, Collections.emptyList());
    }

    @Transactional
    public MissionResponse updateMission(String id, MissionRequest request) {
        Mission m = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission not found: " + id));
        m.setTitle(request.getTitle());
        m.setDescription(request.getDescription());
        m.setBudget(request.getBudget());
        if (request.getRequiredSkills() != null) {
            m.setRequiredSkills(String.join(",", request.getRequiredSkills()));
        }
        return toResponse(missionRepository.save(m), Collections.emptyList());
    }

    @Transactional
    public void deleteMission(String id) {
        if (!missionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Mission not found: " + id);
        }
        missionRepository.deleteById(id);
    }

    // ── Propositions ──────────────────────────────────────────────────────────

    @Transactional
    public PropositionResponse submitProposition(String missionId, PropositionRequest request) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission not found: " + missionId));

        if (propositionRepository.existsByMissionIdAndFreelancerId(missionId, request.getFreelancerId())) {
            throw new ConflictException("Freelancer already submitted a proposition for this mission");
        }

        Proposition p = Proposition.builder()
                .mission(mission)
                .freelancerId(request.getFreelancerId())
                .freelancerName(request.getFreelancerName())
                .amount(request.getAmount())
                .coverLetter(request.getCoverLetter())
                .build();

        return toPropositionResponse(propositionRepository.save(p));
    }

    public List<PropositionResponse> getPropositions(String missionId) {
        missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission not found: " + missionId));
        return propositionRepository.findByMissionId(missionId).stream()
                .map(this::toPropositionResponse)
                .toList();
    }

    @Transactional
    public PropositionResponse updatePropositionStatus(String propId, PropositionStatusUpdate update) {
        Proposition prop = propositionRepository.findById(propId)
                .orElseThrow(() -> new ResourceNotFoundException("Proposition not found: " + propId));

        if (prop.getStatus() != Proposition.PropositionStatus.PENDING) {
            throw new ConflictException("Proposition already processed: " + prop.getStatus());
        }

        if ("ACCEPTED".equals(update.getStatus())) {
            prop.setStatus(Proposition.PropositionStatus.ACCEPTED);

            // ── Inter-service call 2: SOAP → payment-service ──────────────────
            // Default payee RIB (freelancer) – in real system fetched from profile
            String defaultPayeeRib = "00000000000000000001"; // placeholder
            String payerRib = update.getPayerRib() != null ? update.getPayerRib() : "00000000000000000000";

            InitiatePaymentResponse payResp = paymentSoapClient.initiatePayment(
                    prop.getMission().getId(),
                    prop.getId(),
                    prop.getAmount(),
                    "TND",
                    payerRib,
                    defaultPayeeRib);

            prop.setPaymentId(payResp.getPaymentId());
            prop.setPaymentStatus(
                    PaymentStatusType.PAYMENT_PENDING == payResp.getStatus()
                            ? Proposition.PaymentStatus.PAYMENT_PENDING
                            : Proposition.PaymentStatus.COMPLETED);

            // Update mission status
            prop.getMission().setStatus(Mission.MissionStatus.IN_PROGRESS);
            missionRepository.save(prop.getMission());
        } else {
            prop.setStatus(Proposition.PropositionStatus.REJECTED);
        }

        return toPropositionResponse(propositionRepository.save(prop));
    }

    /**
     * Scheduled job: retry PAYMENT_PENDING propositions every 2 minutes.
     * Simulates the "retry with backoff" for failed payments.
     */
    @Scheduled(fixedDelay = 120_000)
    @Transactional
    public void retryPendingPayments() {
        List<Proposition> pending = propositionRepository.findByPaymentStatusAndStatus(
                Proposition.PaymentStatus.PAYMENT_PENDING,
                Proposition.PropositionStatus.ACCEPTED);

        for (Proposition prop : pending) {
            log.info("[Scheduler] Retrying payment for propositionId={}", prop.getId());
            try {
                InitiatePaymentResponse resp = paymentSoapClient.initiatePayment(
                        prop.getMission().getId(), prop.getId(),
                        prop.getAmount(), "TND",
                        "00000000000000000000", "00000000000000000001");

                if (resp.getStatus() != PaymentStatusType.PAYMENT_PENDING) {
                    prop.setPaymentStatus(Proposition.PaymentStatus.COMPLETED);
                    prop.setPaymentId(resp.getPaymentId());
                    propositionRepository.save(prop);
                    log.info("[Scheduler] Payment completed for propositionId={}", prop.getId());
                }
            } catch (Exception e) {
                log.warn("[Scheduler] Retry failed for propositionId={}: {}", prop.getId(), e.getMessage());
            }
        }
    }

    // ── Mapping helpers ───────────────────────────────────────────────────────

    private MissionResponse toResponse(Mission m, List<FreelancerMatchDto> suggestions) {
        List<String> skills = m.getRequiredSkills() != null && !m.getRequiredSkills().isBlank()
                ? Arrays.asList(m.getRequiredSkills().split(","))
                : Collections.emptyList();
        return MissionResponse.builder()
                .id(m.getId())
                .title(m.getTitle())
                .description(m.getDescription())
                .budget(m.getBudget())
                .status(m.getStatus() != null ? m.getStatus().name() : null)
                .matchStatus(m.getMatchStatus() != null ? m.getMatchStatus().name() : null)
                .clientId(m.getClient() != null ? m.getClient().getId() : null)
                .requiredSkills(skills)
                .suggestedFreelancers(suggestions)
                .createdAt(m.getCreatedAt())
                .updatedAt(m.getUpdatedAt())
                .build();
    }

    private PropositionResponse toPropositionResponse(Proposition p) {
        return PropositionResponse.builder()
                .id(p.getId())
                .missionId(p.getMission() != null ? p.getMission().getId() : null)
                .freelancerId(p.getFreelancerId())
                .freelancerName(p.getFreelancerName())
                .amount(p.getAmount())
                .coverLetter(p.getCoverLetter())
                .status(p.getStatus() != null ? p.getStatus().name() : null)
                .paymentId(p.getPaymentId())
                .paymentStatus(p.getPaymentStatus() != null ? p.getPaymentStatus().name() : null)
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
