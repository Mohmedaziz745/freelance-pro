package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RefundRequest", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "RefundPaymentRequest", namespace = "http://freelance.tn/payment/v1")
public class RefundPaymentRequest {

    @XmlElement(required = true)
    private String paymentId;
    private String reason;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String v) { this.paymentId = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { this.reason = v; }
}
