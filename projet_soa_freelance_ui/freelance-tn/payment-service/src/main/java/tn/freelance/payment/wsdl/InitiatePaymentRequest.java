package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.*;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "PaymentRequest", namespace = "http://freelance.tn/payment/v1")
@XmlRootElement(name = "InitiatePaymentRequest", namespace = "http://freelance.tn/payment/v1")
public class InitiatePaymentRequest {

    @XmlElement(required = true)
    private String missionId;
    @XmlElement(required = true)
    private String propositionId;
    @XmlElement(required = true)
    private BigDecimal amount;
    @XmlElement(required = true)
    private CurrencyType currency;
    @XmlElement(required = true)
    private String payerRib;
    @XmlElement(required = true)
    private String payeeRib;
    private String description;

    public String getMissionId() { return missionId; }
    public void setMissionId(String v) { this.missionId = v; }
    public String getPropositionId() { return propositionId; }
    public void setPropositionId(String v) { this.propositionId = v; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal v) { this.amount = v; }
    public CurrencyType getCurrency() { return currency; }
    public void setCurrency(CurrencyType v) { this.currency = v; }
    public String getPayerRib() { return payerRib; }
    public void setPayerRib(String v) { this.payerRib = v; }
    public String getPayeeRib() { return payeeRib; }
    public void setPayeeRib(String v) { this.payeeRib = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
}
