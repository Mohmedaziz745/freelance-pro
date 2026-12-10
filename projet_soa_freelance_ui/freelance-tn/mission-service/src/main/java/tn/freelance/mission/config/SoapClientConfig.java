package tn.freelance.mission.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpComponentsMessageSender;

@Configuration
public class SoapClientConfig {

    @Value("${payment.ws.url:http://payment-service:8083/ws}")
    private String paymentWsUrl;

    @Value("${payment.ws.connect-timeout:3000}")
    private int connectTimeout;

    @Value("${payment.ws.read-timeout:3000}")
    private int readTimeout;

    @Bean
    public Jaxb2Marshaller paymentMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setContextPath("tn.freelance.payment.wsdl");
        return marshaller;
    }

    @Bean
    public WebServiceTemplate webServiceTemplate(Jaxb2Marshaller paymentMarshaller) {
        WebServiceTemplate template = new WebServiceTemplate();
        template.setMarshaller(paymentMarshaller);
        template.setUnmarshaller(paymentMarshaller);
        template.setDefaultUri(paymentWsUrl);

        // Set explicit connect + read timeouts
        HttpComponentsMessageSender sender = new HttpComponentsMessageSender();
        sender.setConnectionTimeout(connectTimeout);
        sender.setReadTimeout(readTimeout);
        template.setMessageSender(sender);

        return template;
    }
}
