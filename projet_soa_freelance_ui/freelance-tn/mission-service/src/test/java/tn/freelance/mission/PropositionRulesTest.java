package tn.freelance.mission;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import tn.freelance.mission.client.MatchingGrpcClient;
import tn.freelance.mission.client.PaymentSoapClient;
import tn.freelance.mission.dto.PropositionStatusUpdate;
import tn.freelance.mission.exception.ConflictException;
import tn.freelance.mission.exception.ResourceNotFoundException;
import tn.freelance.mission.messaging.MissionEventPublisher;
import tn.freelance.mission.model.Mission;
import tn.freelance.mission.model.Proposition;
import tn.freelance.mission.repository.ClientRepository;
import tn.freelance.mission.repository.MissionRepository;
import tn.freelance.mission.repository.PropositionRepository;
import tn.freelance.mission.service.MissionService;
import tn.freelance.payment.wsdl.InitiatePaymentResponse;
import tn.freelance.payment.wsdl.PaymentStatusType;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PropositionRulesTest {

    @Mock private MissionRepository missionRepository;
    @Mock private ClientRepository clientRepository;
    @Mock private PropositionRepository propositionRepository;
    @Mock private MatchingGrpcClient matchingGrpcClient;
    @Mock private PaymentSoapClient paymentSoapClient;
    @Mock private MissionEventPublisher eventPublisher;

    @InjectMocks
    private MissionService missionService;

    private Mission mission;
    private Proposition proposition;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        mission = Mission.builder()
                .id("m-001")
                .title("Test Mission")
                .status(Mission.MissionStatus.OPEN)
                .build();

        proposition = Proposition.builder()
                .id("p-001")
                .mission(mission)
                .freelancerId("f-001")
                .freelancerName("Alice")
                .amount(new BigDecimal("5000.000"))
                .status(Proposition.PropositionStatus.PENDING)
                .paymentStatus(Proposition.PaymentStatus.NONE)
                .build();
    }

    @Test
    void acceptProposition_triggersSoapPaymentCall() {
        when(propositionRepository.findById("p-001")).thenReturn(Optional.of(proposition));
        when(missionRepository.save(any())).thenReturn(mission);
        when(propositionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        InitiatePaymentResponse payResp = new InitiatePaymentResponse();
        payResp.setPaymentId("pay-123");
        payResp.setStatus(PaymentStatusType.COMPLETED);

        when(paymentSoapClient.initiatePayment(anyString(), anyString(),
                any(), anyString(), anyString(), anyString()))
                .thenReturn(payResp);

        PropositionStatusUpdate update = new PropositionStatusUpdate();
        update.setStatus("ACCEPTED");
        update.setPayerRib("12345678901234567890");

        var response = missionService.updatePropositionStatus("p-001", update);

        assertThat(response.getStatus()).isEqualTo("ACCEPTED");
        assertThat(response.getPaymentId()).isEqualTo("pay-123");
        verify(paymentSoapClient, times(1)).initiatePayment(
                anyString(), anyString(), any(), anyString(), anyString(), anyString());
    }

    @Test
    void acceptAlreadyAcceptedProposition_throwsConflict() {
        proposition.setStatus(Proposition.PropositionStatus.ACCEPTED);
        when(propositionRepository.findById("p-001")).thenReturn(Optional.of(proposition));

        PropositionStatusUpdate update = new PropositionStatusUpdate();
        update.setStatus("ACCEPTED");

        assertThatThrownBy(() -> missionService.updatePropositionStatus("p-001", update))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("ACCEPTED");
    }

    @Test
    void updateStatus_propositionNotFound_throwsNotFound() {
        when(propositionRepository.findById("non-existent")).thenReturn(Optional.empty());

        PropositionStatusUpdate update = new PropositionStatusUpdate();
        update.setStatus("REJECTED");

        assertThatThrownBy(() -> missionService.updatePropositionStatus("non-existent", update))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void paymentServiceDown_fallbackSetsPendingStatus() {
        when(propositionRepository.findById("p-001")).thenReturn(Optional.of(proposition));
        when(missionRepository.save(any())).thenReturn(mission);
        when(propositionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Simulate circuit breaker fallback returning PAYMENT_PENDING
        InitiatePaymentResponse fallback = new InitiatePaymentResponse();
        fallback.setPaymentId("PENDING-12345");
        fallback.setStatus(PaymentStatusType.PAYMENT_PENDING);
        fallback.setMessage("Payment queued");

        when(paymentSoapClient.initiatePayment(anyString(), anyString(),
                any(), anyString(), anyString(), anyString()))
                .thenReturn(fallback);

        PropositionStatusUpdate update = new PropositionStatusUpdate();
        update.setStatus("ACCEPTED");
        update.setPayerRib("12345678901234567890");

        var response = missionService.updatePropositionStatus("p-001", update);

        assertThat(response.getPaymentStatus()).isEqualTo("PAYMENT_PENDING");
    }
}
