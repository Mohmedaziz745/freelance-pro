package tn.freelance.payment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;

import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class PaymentEndpointTest {

    @Autowired
    private ApplicationContext applicationContext;

    private MockWebServiceClient mockClient;

    @BeforeEach
    void setUp() {
        mockClient = MockWebServiceClient.createClient(applicationContext);
    }

    @Test
    void initiatePayment_validRequest_returnsCompleted() {
        String request = """
                <InitiatePaymentRequest xmlns="http://freelance.tn/payment/v1">
                    <missionId>mission-123</missionId>
                    <propositionId>prop-456</propositionId>
                    <amount>1500.000</amount>
                    <currency>TND</currency>
                    <payerRib>12345678901234567890</payerRib>
                    <payeeRib>09876543210987654321</payeeRib>
                    <description>Test payment</description>
                </InitiatePaymentRequest>
                """;

        mockClient.sendRequest(withPayload(new StringSource(request)))
                .andExpect(noFault());
    }

    @Test
    void initiatePayment_invalidRib_returnsSoapFault() {
        String request = """
                <InitiatePaymentRequest xmlns="http://freelance.tn/payment/v1">
                    <missionId>mission-123</missionId>
                    <propositionId>prop-456</propositionId>
                    <amount>1500.000</amount>
                    <currency>TND</currency>
                    <payerRib>INVALID</payerRib>
                    <payeeRib>09876543210987654321</payeeRib>
                </InitiatePaymentRequest>
                """;

        mockClient.sendRequest(withPayload(new StringSource(request)))
                .andExpect(clientOrSenderFault());
    }
}
