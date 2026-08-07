package org.tuiken.monarchyback.neo4j;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.Driver;
import org.neo4j.driver.reactivestreams.ReactiveSession;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class Neo4jKeepAliveScheduler {

    private final Driver driver;

    // Runs every day at 3:00 AM (Server Time)
    // Cron format: second, minute, hour, day, month, day-of-week
    @Scheduled(cron = "0 0 3 * * *")
    public void pingAura() {
        log.info("Sending daily keep-alive ping to Neo4j Aura...");

        Mono.usingWhen(
                        Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                        session -> Mono.fromDirect(session.executeRead(tx ->
                                Mono.fromDirect(tx.run("RETURN 1"))
                        )),
                        ReactiveSession::close
                )
                .subscribe(
                        result -> log.info("Neo4j Aura keep-alive successful (database is active)."),
                        error -> log.error("Failed to send keep-alive ping to Neo4j Aura", error)
                );
    }
}