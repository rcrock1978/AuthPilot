package com.authpilot.pa_packet_assembly.infrastructure;

import com.authpilot.pa_packet_assembly.domain.PacketNarrative;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PacketNarrativeRepository extends JpaRepository<PacketNarrative, UUID> {
    List<PacketNarrative> findByPacketId(UUID packetId);
}
