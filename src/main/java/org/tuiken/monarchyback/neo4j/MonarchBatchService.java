package org.tuiken.monarchyback.neo4j;

import lombok.RequiredArgsConstructor;
import org.neo4j.driver.*;
import org.neo4j.driver.reactivestreams.ReactiveResult;
import org.neo4j.driver.reactivestreams.ReactiveSession;
import org.springframework.stereotype.Service;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;
import reactor.core.publisher.Mono;

import java.util.*;

@Service
@RequiredArgsConstructor
public class MonarchBatchService {

    private final Driver driver;

    // ---------------------------------------------------------
    // MOTHERS
    // ---------------------------------------------------------
    public Mono<Map<String, MonarchNode>> loadMothers(Set<String> uuids) {
        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)<-[:MOTHER_OF]-(mother:Monarch)
            RETURN m.uuid AS childUuid, mother
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("childUuid").asString(),
                                        record -> {
                                            Value mv = record.get("mother");
                                            if (mv.isNull()) return null;
                                            try {
                                                return NodeMapper.buildMonarchNode(mv.asNode());
                                            } catch (Exception e) {
                                                return null;
                                            }
                                        }
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            // Ensure all requested keys are present in the map
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // FATHERS
    // ---------------------------------------------------------
    public Mono<Map<String, MonarchNode>> loadFathers(Set<String> uuids) {
        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)<-[:FATHER_OF]-(father:Monarch)
            RETURN m.uuid AS childUuid, father
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("childUuid").asString(),
                                        record -> {
                                            Value fv = record.get("father");
                                            if (fv.isNull()) return null;
                                            try {
                                                return NodeMapper.buildMonarchNode(fv.asNode());
                                            } catch (Exception e) {
                                                return null;
                                            }
                                        }
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // CHILDREN (both paternal + maternal)
    // ---------------------------------------------------------
    public Mono<Map<String, List<MonarchNode>>> loadChildren(Set<String> uuids) {
        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)-[:FATHER_OF|MOTHER_OF]->(child:Monarch)
            RETURN m.uuid AS parentUuid, collect(child) AS children
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("parentUuid").asString(),
                                        record -> record.get("children")
                                                .asList(v -> v.isNull() ? null : NodeMapper.buildMonarchNode(v.asNode()))
                                                .stream()
                                                .filter(Objects::nonNull)
                                                .toList()
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, List.of()));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // REIGNS
    // ---------------------------------------------------------
    public Mono<Map<String, List<ReignNode>>> loadReigns(Set<String> uuids) {
        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)-[:RULED_IN]->(r:Reign)
            RETURN m.uuid AS monarchUuid, collect(r) AS reigns
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("monarchUuid").asString(),
                                        record -> record.get("reigns")
                                                .asList(v -> v.isNull() ? null : NodeMapper.buildReignNode(v.asNode()))
                                                .stream()
                                                .filter(Objects::nonNull)
                                                .toList()
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, List.of()));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // PREDECESSOR
    // ---------------------------------------------------------
    public Mono<Map<String, ReignNode>> loadPredecessor(Set<String> uuids) {
        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)-[:PREDECESSOR]->(predecessor:Reign)
            RETURN r.uuid AS successorUuid, predecessor
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("successorUuid").asString(),
                                        record -> {
                                            Value pv = record.get("predecessor");
                                            if (pv.isNull()) return null;
                                            try {
                                                return NodeMapper.buildReignNode(pv.asNode());
                                            } catch (Exception e) {
                                                return null;
                                            }
                                        }
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // SUCCESSOR
    // ---------------------------------------------------------
    public Mono<Map<String, ReignNode>> loadSuccessor(Set<String> uuids) {
        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)<-[:PREDECESSOR]-(successor:Reign)
            RETURN r.uuid AS predecessorUuid, successor
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("predecessorUuid").asString(),
                                        record -> {
                                            Value sv = record.get("successor");
                                            if (sv.isNull()) return null;
                                            try {
                                                return NodeMapper.buildReignNode(sv.asNode());
                                            } catch (Exception e) {
                                                return null;
                                            }
                                        }
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    // ---------------------------------------------------------
    // MONARCH IN REIGN
    // ---------------------------------------------------------
    public Mono<Map<String, MonarchNode>> loadMonarch(Set<String> uuids) {
        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)<-[:RULED_IN]-(monarch:Monarch)
            RETURN r.uuid AS reignUuid, monarch
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("uuids", uuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("reignUuid").asString(),
                                        record -> {
                                            Value mv = record.get("monarch");
                                            if (mv.isNull()) return null;
                                            try {
                                                return NodeMapper.buildMonarchNode(mv.asNode());
                                            } catch (Exception e) {
                                                return null;
                                            }
                                        }
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            uuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    public Mono<Map<String, ReignNode>> loadLatestReigns(Set<String> throneUuids) {
        String cypher = """
        MATCH (t:Throne)
        WHERE t.uuid IN $throneUuids
        OPTIONAL MATCH (t)-[:LATEST_REIGN]->(r:Reign)
        RETURN t.uuid AS throneUuid, r AS reign
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("throneUuids", throneUuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("throneUuid").asString(),
                                        record -> record.get("reign").isNull() ? null : NodeMapper.buildReignNode(record.get("reign").asNode())
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            throneUuids.forEach(uuid -> resultMap.putIfAbsent(uuid, null));
            return resultMap;
        });
    }

    public Mono<Map<String, List<ReignNode>>> loadThroneReigns(Set<String> throneUuids) {
        String cypher = """
        MATCH (t:Throne)
        WHERE t.uuid IN $throneUuids
                OPTIONAL MATCH (t)-[:WAS_RULER]->(r:Reign)
                RETURN t.uuid AS throneUuid, collect(r) AS reigns
        """;

        return Mono.usingWhen(
                Mono.fromSupplier(() -> driver.session(ReactiveSession.class)),
                session -> Mono.fromDirect(session.executeRead(tx ->
                        Mono.fromDirect(tx.run(cypher, Map.of("throneUuids", throneUuids)))
                                .flatMapMany(ReactiveResult::records)
                                .collectMap(
                                        record -> record.get("throneUuid").asString(),
                                        record -> record.get("reigns")
                                                .asList(v -> v.isNull() ? null : NodeMapper.buildReignNode(v.asNode()))
                                                .stream()
                                                .filter(Objects::nonNull)
                                                .toList()
                                )
                )),
                ReactiveSession::close
        ).map(resultMap -> {
            throneUuids.forEach(uuid -> resultMap.putIfAbsent(uuid, List.of()));
            return resultMap;
        });
    }

}