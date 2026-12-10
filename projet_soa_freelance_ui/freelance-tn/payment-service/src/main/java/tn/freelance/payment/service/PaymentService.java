package tn.freelance.payment.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.freelance.payment.exception.InsufficientFundsException;
import tn.freelance.payment.exception.InvalidRibException;
import tn.freelance.payment.model.Payment;
import tn.freelance.payment.repository.PaymentRepository;
import tn.freelance.payment.wsdl.*;

import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.util.GregorianCalendar;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class PaymentService {

    private static final BigDecimal FEE_RATE   = new BigDecimal("0.015"); // 1.5%
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1.000");

    private final PaymentRepository paymentRepository;

    // ── InitiatePayment ───────────────────────────────────────────────────────

    @Transactional
    public InitiatePaymentResponse initiatePayment(InitiatePaymentRequest request) {
        log.info("[SOAP] InitiatePayment mission={} amount={} currency={}",
                request.getMissionId(), request.getAmount(), request.getCurrency());

        validateRib(request.getPayerRib());
        validateRib(request.getPayeeRib());
        validateAmount(request.getAmount());

        BigDecimal fees = request.getAmount()
                .multiply(FEE_RATE)
                .setScale(3, RoundingMode.HALF_UP);

        Payment payment = Payment.builder()
                .missionId(request.getMissionId())
                .propositionId(request.getPropositionId())
                .amount(request.getAmount())
                .currency(request.getCurrency().value())
                .payerRib(request.getPayerRib())
                .payeeRib(request.getPayeeRib())
                .fees(fees)
                .description(request.getDescription())
                .status(Payment.PaymentStatus.COMPLETED)
                .processedAt(Instant.now())
                .build();

        payment = paymentRepository.save(payment);
        log.info("[SOAP] Payment completed id={}", payment.getId());

        InitiatePaymentResponse response = new InitiatePaymentResponse();
        response.setPaymentId(payment.getId());
        response.setStatus(PaymentStatusType.COMPLETED);
        response.setMessage("Payment processed successfully by La Poste Tunisienne");
        response.setFees(fees);
        response.setProcessedAt(toXmlDate(payment.getProcessedAt()));
        return response;
    }

    // ── GetPaymentStatus ──────────────────────────────────────────────────────

    public GetPaymentStatusResponse getPaymentStatus(GetPaymentStatusRequest request) {
        log.info("[SOAP] GetPaymentStatus id={}", request.getPaymentId());

        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new RuntimeException("Payment not found: " + request.getPaymentId()));

        GetPaymentStatusResponse response = new GetPaymentStatusResponse();
        response.setPaymentId(payment.getId());
        response.setStatus(PaymentStatusType.fromValue(payment.getStatus().name()));
        response.setAmount(payment.getAmount());
        response.setCurrency(CurrencyType.fromValue(payment.getCurrency()));
        response.setUpdatedAt(toXmlDate(payment.getProcessedAt() != null
                ? payment.getProcessedAt() : payment.getCreatedAt()));
        return response;
    }

    // ── RefundPayment ─────────────────────────────────────────────────────────

    @Transactional
    public RefundPaymentResponse refundPayment(RefundPaymentRequest request) {
        log.info("[SOAP] RefundPayment id={}", request.getPaymentId());

        Payment payment = paymentRepository.findById(request.getPaymentId())
                .orElseThrow(() -> new RuntimeException("Payment not found: " + request.getPaymentId()));

        if (payment.getStatus() != Payment.PaymentStatus.COMPLETED) {
            throw new InsufficientFundsException(
                    "Cannot refund payment in status: " + payment.getStatus());
        }

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment.setProcessedAt(Instant.now());
        paymentRepository.save(payment);

        RefundPaymentResponse response = new RefundPaymentResponse();
        response.setRefundId("REFUND-" + System.currentTimeMillis());
        response.setPaymentId(payment.getId());
        response.setStatus(PaymentStatusType.REFUNDED);
        response.setMessage("Refund processed successfully");
        return response;
    }

    // ── Validation helpers ────────────────────────────────────────────────────

    private void validateRib(String rib) {
        if (rib == null || !rib.matches("[0-9]{20}")) {
            throw new InvalidRibException(rib);
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(MIN_AMOUNT) < 0) {
            throw new InsufficientFundsException(
                    "Amount must be at least " + MIN_AMOUNT + " TND");
        }
    }

    private XMLGregorianCalendar toXmlDate(Instant instant) {
        try {
            GregorianCalendar cal = GregorianCalendar.from(
                    instant.atZone(ZoneId.of("Africa/Tunis")));
            return DatatypeFactory.newInstance().newXMLGregorianCalendar(cal);
        } catch (Exception e) {
            return null;
        }
    }
}
