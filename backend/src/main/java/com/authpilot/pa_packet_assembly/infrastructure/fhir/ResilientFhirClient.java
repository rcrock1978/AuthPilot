package com.authpilot.pa_packet_assembly.infrastructure.fhir;

import ca.uhn.fhir.rest.client.api.IGenericClient;
import ca.uhn.fhir.rest.gclient.IQuery;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraps a HAPI FHIR client with bounded retries. Edge case in spec: "What
 * happens when the EHR is unreachable during packet assembly?"
 */
@Component
public class ResilientFhirClient {

    private final IGenericClient client;
    private final int maxAttempts;

    public ResilientFhirClient(IGenericClient client,
                               @org.springframework.beans.factory.annotation.Value("${authpilot.ehr.max-retries:5}") int maxAttempts) {
        this.client = client;
        this.maxAttempts = maxAttempts;
    }

    public <T extends Resource> List<T> fetchByPatient(String patientFhirId, Class<T> type) {
        long backoffMs = 250;
        RuntimeException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                IQuery<Bundle> search = client.search()
                    .forResource(type)
                    .where(org.hl7.fhir.r4.model.Patient.PATIENT.hasId(patientFhirId))
                    .returnBundle(Bundle.class);
                Bundle bundle = search.execute();
                List<T> out = new ArrayList<>();
                bundle.getEntry().forEach(e -> out.add((T) e.getResource()));
                return out;
            } catch (RuntimeException e) {
                last = e;
                try { Thread.sleep(backoffMs); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new ResourceAccessException("interrupted", ie);
                }
                backoffMs = Math.min(backoffMs * 2, 5_000);
            }
        }
        throw new ResourceAccessException("EHR unreachable after " + maxAttempts + " attempts", last);
    }
}
