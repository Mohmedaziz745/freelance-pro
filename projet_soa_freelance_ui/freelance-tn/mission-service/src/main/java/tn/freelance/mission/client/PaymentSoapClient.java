package tn.freelance.mission.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.ws.client.core.WebServiceTemplate;
import tn.freelance.payment.wsdl.*;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentSoapClient {

    private final WebServiceTemplate webServiceTemplate;

    /**
     * Initiates an escrow payment via SOAP.
     * Circuit breaker protects against payment-service downtime.
     * Fallback: returns a PAYMENT_PENDING pseudo-response.
     */
    @CircuitBreaker(name = "payment-soap", fallbackMethod = "initiatePaymentFallback")
    public InitiatePaymentResponse initiatePayment(
            String missionId,
            String propositionId,
            BigDecimal amount,
            String currency,
            String payerRib,
            String payeeRib) {

        log.info("[SOAP] InitiatePayment mission={} proposition={} amount={} {}",
                missionId, propositionId, amount, currency);

        InitiatePaymentRequest request = new InitiatePaymentRequest();
        request.setMissionId(missionId);
        request.setPropositionId(propositionId);
        request.setAmount(amount);
        request.setCurrency(CurrencyType.fromValue(currency));
        request.setPayerRib(payerRib);
        request.setPayeeRib(payeeRib);
        request.setDescription("Escrow payment for mission " + missionId);

        return (InitiatePaymentResponse) webServiceTemplate.marshalSendAndReceive(request);
    }

    /** Fallback: circuit is open or timeout – save as PAYMENT_PENDING */
    public InitiatePaymentResponse initiatePaymentFallback(
            String missionId, String propositionId,
            BigDecimal amount, String currency,
            String payerRib, String payeeRib,
            Exception ex) {

        log.warn("[SOAP] InitiatePayment fallback – circuit open or timeout. Reason: {}", ex.getMessage());

        InitiatePaymentResponse fallback = new InitiatePaymentResponse();
        fallback.setPaymentId("PENDING-" + System.currentTimeMillis());
        fallback.setStatus(PaymentStatusType.PAYMENT_PENDING);
        fallback.setMessage("Payment queued – will be retried automatically");
        return fallback;
    }

    @CircuitBreaker(name = "payment-soap", fallbackMethod = "getPaymentStatusFallback")
    public GetPaymentStatusResponse getPaymentStatus(String paymentId) {
        log.info("[SOAP] GetPaymentStatus paymentId={}", paymentId);

        GetPaymentStatusRequest request = new GetPaymentStatusRequest();
        request.setPaymentId(paymentId);

        return (GetPaymentStatusResponse) webServiceTemplate.marshalSendAndReceive(request);
    }

    public GetPaymentStatusResponse getPaymentStatusFallback(String paymentId, Exception ex) {
        log.warn("[SOAP] GetPaymentStatus fallback paymentId={}: {}", paymentId, ex.getMessage());
        GetPaymentStatusResponse resp = new GetPaymentStatusResponse();
        resp.setPaymentId(paymentId);
        resp.setStatus(PaymentStatusType.PAYMENT_PENDING);
        return resp;
    }
}
