package com.authpilot.pa_packet_assembly.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "packet_item")
public class PacketItem {

    @Id
    private UUID id;

    @Column(name = "packet_id", nullable = false)
    private UUID packetId;

    @Column(name = "requirement_code", nullable = false)
    private String requirementCode;

    @Column(name = "fhir_resource_type", nullable = false)
    private String fhirResourceType;

    @Column(name = "fhir_resource_id", nullable = false)
    private String fhirResourceId;

    @Column(name = "redacted_excerpt")
    private String redactedExcerpt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getPacketId() { return packetId; }
    public void setPacketId(UUID id) { this.packetId = id; }
    public String getRequirementCode() { return requirementCode; }
    public void setRequirementCode(String s) { this.requirementCode = s; }
    public String getFhirResourceType() { return fhirResourceType; }
    public void setFhirResourceType(String s) { this.fhirResourceType = s; }
    public String getFhirResourceId() { return fhirResourceId; }
    public void setFhirResourceId(String s) { this.fhirResourceId = s; }
    public String getRedactedExcerpt() { return redactedExcerpt; }
    public void setRedactedExcerpt(String s) { this.redactedExcerpt = s; }
}
