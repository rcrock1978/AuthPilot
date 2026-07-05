package com.authpilot.pa_packet_assembly.infrastructure.fhir;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.client.api.IGenericClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FhirClient {

    @Bean
    public FhirContext fhirContext() {
        return FhirContext.forR4();
    }

    @Bean
    public IGenericClient fhirR4Client(FhirContext ctx,
                                       @Value("${authpilot.ehr.fhir-base-url}") String baseUrl) {
        return ctx.newRestfulGenericClient(baseUrl);
    }
}
