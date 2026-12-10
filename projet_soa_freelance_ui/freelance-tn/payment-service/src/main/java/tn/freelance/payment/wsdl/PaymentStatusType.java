package tn.freelance.payment.wsdl;

import jakarta.xml.bind.annotation.XmlEnum;
import jakarta.xml.bind.annotation.XmlType;

@XmlType(name = "PaymentStatusType")
@XmlEnum
public enum PaymentStatusType {
    PENDING, COMPLETED, FAILED, REFUNDED, PAYMENT_PENDING;

    public String value() {
        return name();
    }

    public static PaymentStatusType fromValue(String v) {
        return valueOf(v);
    }
}
