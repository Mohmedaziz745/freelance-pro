package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;
import javax.xml.datatype.XMLGregorianCalendar;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "PaymentResponse", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "InitiatePaymentResponse", namespace = "http://freelance.tn/payment/v1")
public class InitiatePaymentResponse {

    @XmlElement(required = true)
    private String paymentId;
    @XmlElement(required = true)
    private PaymentStatusType status;
    private String message;
    private BigDecimal fees;
    private XMLGregorianCalendar processedAt;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String v) { this.paymentId = v; }
    public PaymentStatusType getStatus() { return status; }
    public void setStatus(PaymentStatusType v) { this.status = v; }
    public String getMessage() { return message; }
    public void setMessage(String v) { this.message = v; }
    public BigDecimal getFees() { return fees; }
    public void setFees(BigDecimal v) { this.fees = v; }
    public XMLGregorianCalendar getProcessedAt() { return processedAt; }
    public void setProcessedAt(XMLGregorianCalendar v) { this.processedAt = v; }
}
