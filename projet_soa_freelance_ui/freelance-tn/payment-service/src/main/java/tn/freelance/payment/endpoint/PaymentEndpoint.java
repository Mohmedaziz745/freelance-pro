package tn.freelance.payment.endpoint;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import tn.freelance.payment.service.PaymentService;
import tn.freelance.payment.wsdl.*;

/**
 * Spring-WS endpoint exposing SOAP operations.
 * Namespace matches the XSD targetNamespace.
 */
@Endpoint
@RequiredArgsConstructor
@Slf4j
public class PaymentEndpoint {

    private static final String NAMESPACE = "http://freelance.tn/payment/v1";

    private final PaymentService paymentService;

    @PayloadRoot(namespace = NAMESPACE, localPart = "InitiatePaymentRequest")
    @ResponsePayload
    public InitiatePaymentResponse initiatePayment(
            @RequestPayload InitiatePaymentRequest request) {
        return paymentService.initiatePayment(request);
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "GetPaymentStatusRequest")
    @ResponsePayload
    public GetPaymentStatusResponse getPaymentStatus(
            @RequestPayload GetPaymentStatusRequest request) {
        return paymentService.getPaymentStatus(request);
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "RefundPaymentRequest")
    @ResponsePayload
    public RefundPaymentResponse refundPayment(
            @RequestPayload RefundPaymentRequest request) {
        return paymentService.refundPayment(request);
    }
}
