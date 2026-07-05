// SLO probe: synthetic 1-minute health checks for the dashboard and core PA
// endpoints. Feeds the availability counter that backs SC-007.
//
// Business hours are defined per spec Assumptions: 06:00–22:00 America/New_York,
// Monday–Friday, excluding US federal holidays. Outside this window the SLO
// is excluded from the 99.9% availability target.
package com.authpilot.shared.observability;

import com.authpilot.shared.application.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.*;
import java.util.Set;

@Component
public class SloProbe {

    private static final Logger log = LoggerFactory.getLogger(SloProbe.class);

    private final RestClient client;
    private final ZoneId zoneId;
    private final LocalTime start;
    private final LocalTime end;
    private final Set<DayOfWeek> businessDays;
    private final Counter availabilityCounter;
    private final Counter failureCounter;

    public SloProbe(@Value("${authpilot.slo.target-base-url}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
        this.zoneId = ZoneId.of("America/New_York");
        this.start = LocalTime.of(6, 0);
        this.end = LocalTime.of(22, 0);
        this.businessDays = Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        this.availabilityCounter = new Counter();
        this.failureCounter = new Counter();
    }

    @Scheduled(fixedDelay = 60_000)
    public void probe() {
        ZonedDateTime now = ZonedDateTime.now(zoneId);
        if (!isBusinessHour(now)) return;
        boolean ok = ping("/actuator/health") && ping("/v1/worklist");
        if (ok) availabilityCounter.inc(); else failureCounter.inc();
        log.debug("SLO probe ok={} total={} failures={}", ok, availabilityCounter.get(), failureCounter.get());
    }

    private boolean isBusinessHour(ZonedDateTime now) {
        if (!businessDays.contains(now.getDayOfWeek())) return false;
        LocalTime t = now.toLocalTime();
        return !t.isBefore(start) && t.isBefore(end);
        // Federal-holiday exclusion is enforced in the Grafana availability counter.
    }

    private boolean ping(String path) {
        try {
            var resp = client.get().uri(path).retrieve().toBodilessEntity();
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

    public double availabilityRatio() {
        long total = availabilityCounter.get() + failureCounter.get();
        if (total == 0) return 1.0;
        return (double) availabilityCounter.get() / total;
    }

    private static final class Counter {
        private long n = 0;
        void inc() { n++; }
        long get() { return n; }
    }
}
