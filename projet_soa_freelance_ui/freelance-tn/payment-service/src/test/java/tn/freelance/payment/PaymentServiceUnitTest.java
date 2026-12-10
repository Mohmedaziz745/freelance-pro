package tn.freelance.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import tn.freelance.payment.exception.InsufficientFundsException;
import tn.freelance.payment.exception.InvalidRibException;
import tn.freelance.payment.model.Payment;
import tn.freelance.payment.repository.PaymentRepository;
import tn.freelance.payment.service.PaymentService;
import tn.freelance.payment.wsdl.*;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentServiceUnitTest {

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void initiatePayment_validRequest_returnsCompleted() {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setMissionId("m1");
        req.setPropositionId("p1");
        req.setAmount(new BigDecimal("1500.000"));
        req.setCurrency(CurrencyType.TND);
        req.setPayerRib("12345678901234567890");
        req.setPayeeRib("09876543210987654321");

        Payment savedPayment = Payment.builder()
                .id("pay-001")
                .missionId("m1")
                .amount(new BigDecimal("1500.000"))
                .currency("TND")
                .status(Payment.PaymentStatus.COMPLETED)
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);

        InitiatePaymentResponse response = paymentService.initiatePayment(req);

        assertThat(response.getStatus()).isEqualTo(PaymentStatusType.COMPLETED);
        assertThat(response.getPaymentId()).isEqualTo("pay-001");
        assertThat(response.getFees()).isNotNull();
    }

    @Test
    void initiatePayment_invalidPayerRib_throwsInvalidRibException() {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setMissionId("m1");
        req.setPropositionId("p1");
        req.setAmount(new BigDecimal("1000.000"));
        req.setCurrency(CurrencyType.TND);
        req.setPayerRib("INVALID");
        req.setPayeeRib("09876543210987654321");

        assertThatThrownBy(() -> paymentService.initiatePayment(req))
                .isInstanceOf(InvalidRibException.class)
                .hasMessageContaining("INVALID");
    }

    @Test
    void initiatePayment_amountTooLow_throwsInsufficientFunds() {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setMissionId("m1");
        req.setPropositionId("p1");
        req.setAmount(new BigDecimal("0.500"));
        req.setCurrency(CurrencyType.TND);
        req.setPayerRib("12345678901234567890");
        req.setPayeeRib("09876543210987654321");

        assertThatThrownBy(() -> paymentService.initiatePayment(req))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void fees_calculatedAt1_5Percent() {
        InitiatePaymentRequest req = new InitiatePaymentRequest();
        req.setMissionId("m1");
        req.setPropositionId("p1");
        req.setAmount(new BigDecimal("1000.000"));
        req.setCurrency(CurrencyType.TND);
        req.setPayerRib("12345678901234567890");
        req.setPayeeRib("09876543210987654321");

        Payment saved = Payment.builder()
                .id("pay-002")
                .status(Payment.PaymentStatus.COMPLETED)
                .fees(new BigDecimal("15.000"))
                .build();

        when(paymentRepository.save(any(Payment.class))).thenReturn(saved);

        InitiatePaymentResponse response = paymentService.initiatePayment(req);

        // 1000 * 1.5% = 15 TND
        assertThat(response.getFees()).isEqualByComparingTo(new BigDecimal("15.000"));
    }

    @Test
    void refundPayment_completedPayment_returnsRefunded() {
        Payment payment = Payment.builder()
                .id("pay-003")
                .missionId("m1")
                .amount(new BigDecimal("1000.000"))
                .currency("TND")
                .status(Payment.PaymentStatus.COMPLETED)
                .build();

        when(paymentRepository.findById("pay-003")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RefundPaymentRequest req = new RefundPaymentRequest();
        req.setPaymentId("pay-003");
        req.setReason("Client cancelled");

        RefundPaymentResponse resp = paymentService.refundPayment(req);

        assertThat(resp.getStatus()).isEqualTo(PaymentStatusType.REFUNDED);
        assertThat(resp.getPaymentId()).isEqualTo("pay-003");
    }
}
