package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;
import javax.xml.datatype.XMLGregorianCalendar;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "GetPaymentStatusResponse", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "GetPaymentStatusResponse", namespace = "http://freelance.tn/payment/v1")
public class GetPaymentStatusResponse {

    @XmlElement(required = true)
    private String paymentId;
    @XmlElement(required = true)
    private PaymentStatusType status;
    private BigDecimal amount;
    private CurrencyType currency;
    private XMLGregorianCalendar updatedAt;

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String v) { this.paymentId = v; }
    public PaymentStatusType getStatus() { return status; }
    public void setStatus(PaymentStatusType v) { this.status = v; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal v) { this.amount = v; }
    public CurrencyType getCurrency() { return currency; }
    public void setCurrency(CurrencyType v) { this.currency = v; }
    public XMLGregorianCalendar getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(XMLGregorianCalendar v) { this.updatedAt = v; }
}
