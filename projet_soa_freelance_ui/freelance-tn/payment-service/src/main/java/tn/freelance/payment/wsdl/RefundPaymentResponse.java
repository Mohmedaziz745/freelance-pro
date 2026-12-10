package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RefundResponse", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "RefundPaymentResponse", namespace = "http://freelance.tn/payment/v1")
public class RefundPaymentResponse {

    @XmlElement(required = true)
    private String refundId;
    @XmlElement(required = true)
    private String paymentId;
    @XmlElement(required = true)
    private PaymentStatusType status;
    private String message;

    public String getRefundId() { return refundId; }
    public void setRefundId(String v) { this.refundId = v; }
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String v) { this.paymentId = v; }
    public PaymentStatusType getStatus() { return status; }
    public void setStatus(PaymentStatusType v) { this.status = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { this.message = v; }
}
