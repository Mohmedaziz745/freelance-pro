package tn.freelance.payment.exception;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

@SoapFault(faultCode = FaultCode.CLIENT, faultStringOrReason = "INVALID_RIB")
public class InvalidRibException extends RuntimeException {
    private final String rib;

    public InvalidRibException(String rib) {
        super("Invalid RIB format: " + rib);
        this.rib = rib;
    }

    public String getRib() {
        return rib;
    }
}
