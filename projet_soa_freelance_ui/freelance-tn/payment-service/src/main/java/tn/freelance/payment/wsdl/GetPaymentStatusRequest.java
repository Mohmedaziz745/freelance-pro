package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "GetPaymentStatusRequest", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "GetPaymentStatusRequest", namespace = "http://freelance.tn/payment/v1")
public class GetPaymentStatusRequest {

    @XmlElement(required = true)
    private String paymentId;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String v) { this.paymentId = v; }
}
