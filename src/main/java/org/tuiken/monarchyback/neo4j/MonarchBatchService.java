package org.tuiken.monarchyback.neo4j;

import lombok.RequiredArgsConstructor;
import org.neo4j.driver.*;
import org.neo4j.driver.types.Node;
import org.springframework.stereotype.Service;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class MonarchBatchService {

    private final Driver driver;

    // ---------------------------------------------------------
    // MOTHERS
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, MonarchNode>> loadMothers(Set<String> uuids) {

        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)<-[:MOTHER_OF]-(mother:Monarch)
            RETURN m.uuid AS childUuid, mother
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, MonarchNode> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String childUuid = r.get("childUuid").asString(null);
                            if (childUuid == null) return;

                            Value mv = r.get("mother");
                            Node neo4jNode = null;
                            if (!mv.isNull()) {
                                try {
                                    neo4jNode = mv.asNode();
                                } catch (Exception ignore) {
                                    // not a node, leave as null
                                }
                            }
                            MonarchNode mother = neo4jNode == null
                                    ? null
                                    : NodeMapper.buildMonarchNode(neo4jNode);
                            result.put(childUuid, mother);
                        });
            }

            // Ensure all keys exist
            uuids.forEach(uuid -> result.putIfAbsent(uuid, null));

            return result;
        });
    }

    // ---------------------------------------------------------
    // FATHERS
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, MonarchNode>> loadFathers(Set<String> uuids) {

        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)<-[:FATHER_OF]-(father:Monarch)
            RETURN m.uuid AS childUuid, father
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, MonarchNode> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String childUuid = r.get("childUuid").asString(null);
                            if (childUuid == null) return;

                            Value fv = r.get("father");
                            Node neo4jNode = null;
                            if (!fv.isNull()) {
                                try {
                                    neo4jNode = fv.asNode();
                                } catch (Exception ignore) {
                                    // not a node, leave as null
                                }
                            }
                            MonarchNode father = neo4jNode == null
                                    ? null
                                    : NodeMapper.buildMonarchNode(neo4jNode);
                            result.put(childUuid, father);
                        });
            }
            uuids.forEach(uuid -> result.putIfAbsent(uuid, null));
            return result;
        });
    }

    // ---------------------------------------------------------
    // CHILDREN (both paternal + maternal)
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, List<MonarchNode>>> loadChildren(Set<String> uuids) {

        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)-[:FATHER_OF|MOTHER_OF]->(child:Monarch)
            RETURN m.uuid AS parentUuid, collect(child) AS children
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, List<MonarchNode>> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String parentUuid = r.get("parentUuid").asString(null);
                            if (parentUuid == null) return;

                            List<MonarchNode> kids =
                                    r.get("children")
                                            .asList(v -> v.isNull() ? null : NodeMapper.buildMonarchNode(v.asNode()))
                                            .stream()
                                            .filter(Objects::nonNull)
                                            .toList();

                            result.put(parentUuid, kids);
                        });
            }

            uuids.forEach(uuid -> result.putIfAbsent(uuid, List.of()));

            return result;
        });
    }

    // ---------------------------------------------------------
    // REIGNS
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, List<ReignNode>>> loadReigns(Set<String> uuids) {

        String cypher = """
            MATCH (m:Monarch)
            WHERE m.uuid IN $uuids
            OPTIONAL MATCH (m)-[:RULED_IN]->(r:Reign)
            RETURN m.uuid AS monarchUuid, collect(r) AS reigns
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, List<ReignNode>> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String uuid = r.get("monarchUuid").asString(null);
                            if (uuid == null) return;

                            List<ReignNode> reigns =
                                    r.get("reigns")
                                            .asList(v -> v.isNull() ? null : NodeMapper.buildReignNode(v.asNode()))
                                            .stream()
                                            .filter(Objects::nonNull)
                                            .toList();

                            result.put(uuid, reigns);
                        });
            }

            uuids.forEach(uuid -> result.putIfAbsent(uuid, List.of()));

            return result;
        });
    }

    // ---------------------------------------------------------
    // PREDECESSOR - SUCCESSOR
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, ReignNode>> loadPredecessor(Set<String> uuids) {

        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)-[:PREDECESSOR]->(predecessor:Reign)
            RETURN r.uuid AS successorUuid, predecessor
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, ReignNode> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String successorUuid = r.get("successorUuid").asString(null);
                            if (successorUuid == null) return;

                            Value fv = r.get("predecessor");
                            Node neo4jNode = null;
                            if (!fv.isNull()) {
                                try {
                                    neo4jNode = fv.asNode();
                                } catch (Exception ignore) {
                                    // not a node, leave as null
                                }
                            }
                            ReignNode successor = neo4jNode == null
                                    ? null
                                    : NodeMapper.buildReignNode(neo4jNode);
                            result.put(successorUuid, successor);
                        });
            }
            uuids.forEach(uuid -> result.putIfAbsent(uuid, null));
            return result;
        });
    }
    public CompletableFuture<Map<String, ReignNode>> loadSuccessor(Set<String> uuids) {

        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)<-[:PREDECESSOR]-(successor:Reign)
            RETURN r.uuid AS predecessorUuid, successor
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, ReignNode> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String predecessorUuid = r.get("predecessorUuid").asString(null);
                            if (predecessorUuid == null) return;

                            Value fv = r.get("successor");
                            Node neo4jNode = null;
                            if (!fv.isNull()) {
                                try {
                                    neo4jNode = fv.asNode();
                                } catch (Exception ignore) {
                                    // not a node, leave as null
                                }
                            }
                            ReignNode successor = neo4jNode == null
                                    ? null
                                    : NodeMapper.buildReignNode(neo4jNode);
                            result.put(predecessorUuid, successor);
                        });
            }
            uuids.forEach(uuid -> result.putIfAbsent(uuid, null));
            return result;
        });
    }

    // ---------------------------------------------------------
    // MONARCH IN REIGN
    // ---------------------------------------------------------
    public CompletableFuture<Map<String, MonarchNode>> loadMonarch(Set<String> uuids) {

        String cypher = """
            MATCH (r:Reign)
            WHERE r.uuid IN $uuids
            OPTIONAL MATCH (r)<-[:RULED_IN]-(monarch:Monarch)
            RETURN r.uuid AS reignUuid, monarch
        """;

        return CompletableFuture.supplyAsync(() -> {
            Map<String, MonarchNode> result = new HashMap<>();

            try (Session session = driver.session()) {
                session.run(cypher, Map.of("uuids", uuids))
                        .list()
                        .forEach(r -> {
                            String reignUuid = r.get("reignUuid").asString(null);
                            if (reignUuid == null) return;

                            Value fv = r.get("monarch");
                            Node neo4jNode = null;
                            if (!fv.isNull()) {
                                try {
                                    neo4jNode = fv.asNode();
                                } catch (Exception ignore) {
                                    // not a node, leave as null
                                }
                            }
                            MonarchNode monarch = neo4jNode == null
                                    ? null
                                    : NodeMapper.buildMonarchNode(neo4jNode);
                            result.put(reignUuid, monarch);
                        });
            }
            uuids.forEach(uuid -> result.putIfAbsent(uuid, null));
            return result;
        });
    }
}