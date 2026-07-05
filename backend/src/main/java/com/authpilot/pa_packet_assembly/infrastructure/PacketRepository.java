package com.authpilot.pa_packet_assembly.infrastructure;

import com.authpilot.pa_packet_assembly.domain.Packet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PacketRepository extends JpaRepository<Packet, UUID> {
    Optional<Packet> findByPriorAuthId(UUID priorAuthId);
}
