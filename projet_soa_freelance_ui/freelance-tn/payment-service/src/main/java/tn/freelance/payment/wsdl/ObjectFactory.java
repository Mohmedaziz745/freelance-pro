package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.XmlRegistry;

@XmlRegistry
public class ObjectFactory {
    public InitiatePaymentRequest createInitiatePaymentRequest() { return new InitiatePaymentRequest(); }
    public InitiatePaymentResponse createInitiatePaymentResponse() { return new InitiatePaymentResponse(); }
    public GetPaymentStatusRequest createGetPaymentStatusRequest() { return new GetPaymentStatusRequest(); }
    public GetPaymentStatusResponse createGetPaymentStatusResponse() { return new GetPaymentStatusResponse(); }
    public RefundPaymentRequest createRefundPaymentRequest() { return new RefundPaymentRequest(); }
    public RefundPaymentResponse createRefundPaymentResponse() { return new RefundPaymentResponse(); }
}
