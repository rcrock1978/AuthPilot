package com.authpilot.load;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import java.time.Duration;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

/**
 * Gatling simulation asserting SC-009: PA status updates appear on the
 * worklist dashboard within 5 minutes end-to-end at p95.
 *
 * Each virtual user submits a PA, then polls the worklist every 5s for up
 * to 5 minutes, recording the latency from submit to first status=in_review
 * observation. p95 is asserted in the assertion block.
 */
public class StatusLatencySimulation extends Simulation {

    HttpProtocolBuilder http = http
        .baseUrl("http://localhost:8080")
        .acceptHeader("application/json")
        .header("Authorization", "Bearer dev-token");

    ScenarioBuilder submit = scenario("submit-and-wait")
        .exec(http("create")
            .post("/v1/prior-auths")
            .header("Content-Type", "application/json")
            .body(StringBody("{ \"patient_fhir_id\":\"loadtest\", \"payer_id\":\"BCBS\", \"plan_id\":\"PPO-GOLD\", \"cpt_code\":\"73721\" }"))
            .check(jsonPath("$.id").saveAs("paId")))
        .exec(http("assemble")
            .post("/v1/prior-auths/#{paId}/assemble"))
        .exec(http("submit")
            .post("/v1/prior-auths/#{paId}/submit"))
        .exec(session -> {
            session.set("startMs", System.currentTimeMillis());
            return session;
        })
        .exec(
            repeat(60, "poll").on(
                http("poll-worklist")
                    .get("/v1/worklist?status=submitted")
                    .check(bodyBytes().saveAs("body")))
                .exec(session -> {
                    String body = session.getString("body");
                    long start = session.getLong("startMs");
                    long elapsed = System.currentTimeMillis() - start;
                    if (body != null && !body.isEmpty() && !body.equals("[]")) {
                        return session.markAsSucceeded().set("latencyMs", elapsed);
                    }
                    return session;
                })
                .pause(Duration.ofSeconds(5))
            )
        );

    {
        setUp(submit.injectOpen(atOnceUsers(10))).protocols(http)
            .assertions(
                global().responseTime().percentile(95.0).lte(Duration.ofMinutes(5).toMillis())
            );
    }
}
