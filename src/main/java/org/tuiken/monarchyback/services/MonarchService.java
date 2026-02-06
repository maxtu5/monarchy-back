package org.tuiken.monarchyback.services;

import lombok.RequiredArgsConstructor;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Service;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.input.MonarchFilterOrder.*;
import org.tuiken.monarchyback.neo4j.NodeMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MonarchService {

    private final Neo4jClient neo4j;

    record QueryWithParams(String query, Map<String, Object> params) {}

    record YearRange(Integer from, Integer to, Boolean nullable) {}

    public List<MonarchNode> queryMonarchs(
            MonarchFilter filter,
            MonarchOrder order,
            int skip,
            int limit
    ) {
        QueryWithParams cypherQuery = buildCypherQuery(filter, order, skip, limit);

        return new ArrayList<>(
                neo4j.query(cypherQuery.query())
                        .bindAll(cypherQuery.params())
                        .fetchAs(MonarchNode.class)
                        .mappedBy((ts, rec) -> NodeMapper.buildMonarchNode(rec.get("m").asNode()))
                        .all()
        );
    }

    private QueryWithParams buildCypherQuery(MonarchFilter filter, MonarchOrder order, int skip, int limit) {
        StringBuilder cypher = new StringBuilder("MATCH (m:Monarch) ");
        Map<String, Object> params = new HashMap<>();

        List<String> where = new ArrayList<>();

        // Lifetime filter
        if (filter != null && filter.lifetime() != null) {
            YearRange r = parseRange(filter.lifetime().range().from());
            YearRange r2 = parseRange(filter.lifetime().range().to());

            where.add("m.birth IS NOT NULL");

            if (r.from != null) {
                where.add("toInteger(left(toString(m.birth),4)) >= $lifeFrom");
                params.put("lifeFrom", r.from);
            }
            if (r.to != null) {
                where.add("toInteger(left(toString(m.birth),4)) <= $lifeTo");
                params.put("lifeTo", r.to);
            }

            if (r2 != null && r2.to == null) {
                where.add("m.death IS NULL");
            }
        }

        // Reign time filter
        boolean hasReignFilter = filter != null && filter.reigntime() != null;

        if (hasReignFilter) {
            YearRange r = parseRange(filter.reigntime().range().from());
            YearRange r2 = parseRange(filter.reigntime().range().to());

            cypher.append("""
            OPTIONAL MATCH (m)-[:RULED_IN]->(r:Reign)
            WITH m, collect(r) AS reigns
        """);

            where.add("size(reigns) > 0");

            if (r.from != null) {
                where.add("any(x IN reigns WHERE toInteger(left(toString(x.start),4)) >= $reignFrom)");
                params.put("reignFrom", r.from);
            }
            if (r.to != null) {
                where.add("any(x IN reigns WHERE toInteger(left(toString(x.start),4)) <= $reignTo)");
                params.put("reignTo", r.to);
            }
            if (r2.from != null) {
                String queryLine = "any(x IN reigns WHERE toInteger(left(toString(x.end),4)) >= $reignFrom";
                queryLine += r2.nullable() ? " OR x.end IS NULL)" : ")";
                where.add(queryLine);
                params.put("reignFrom", r2.from);
            }
            if (r2.to != null) {
                where.add("any(x IN reigns WHERE toInteger(left(toString(x.end),4)) <= $reignTo)");
                params.put("reignTo", r2.to);
            }
        }

        // Text search
        if (filter != null && filter.search() != null && filter.search().name() != null) {
            where.add("toLower(m.name) CONTAINS toLower($searchName)");
            params.put("searchName", filter.search().name());
        }

        // WHERE clause
        if (!where.isEmpty()) {
            cypher.append(" WHERE ").append(String.join(" AND ", where));
        }

        // ORDER
        cypher.append(" RETURN m ");
        if (order != null) {
            switch (order) {
                case birth -> cypher.append(" ORDER BY m.birth ");
                case name -> cypher.append(" ORDER BY m.name ");
                case start -> cypher.append(" ORDER BY m.birth ");
                case random -> cypher.append(" ORDER BY rand() ");
            }
        }

        // Pagination
        cypher.append(" SKIP $skip LIMIT $limit");
        params.put("skip", skip);
        params.put("limit", limit);

        return new QueryWithParams(cypher.toString(), params);
    }

    private YearRange parseRange(String s) {
        if (s == null || s.isBlank()) {
            return new YearRange(null, null, false);
        }

        s = s.trim();

        // literal "null"
        if (s.equalsIgnoreCase("null")) {
            return new YearRange(null, null, true);
        }

        boolean nullable = false;
        // support "1900-infinity|null"
        if (s.contains("|")) {
            nullable = s.split("\\|")[1].trim().equalsIgnoreCase("null");
            s = s.split("\\|")[0].trim();
        }

        // single year: "1800"
        if (!s.contains("-")) {
            Integer year = parseYearSafe(s);
            return new YearRange(year, year, nullable);
        }

        // range: "1800-1850", "1800-", "-1850"
        String[] parts = s.split("-", 2);

        String fromStr = parts.length > 0 ? parts[0].trim() : "";
        String toStr   = parts.length > 1 ? parts[1].trim() : "";

        Integer from = parseYearOrInfinity(fromStr);
        Integer to   = parseYearOrInfinity(toStr);

        return new YearRange(from, to, nullable);
    }

    private Integer parseYearOrInfinity(String s) {
        if (s == null || s.isBlank() || s.equalsIgnoreCase("infinity")) {
            return null;
        }
        return parseYearSafe(s);
    }

    private Integer parseYearSafe(String s) {
        try {
            return Integer.valueOf(s);
        } catch (Exception e) {
            return null; // or throw if you want strict validation
        }
    }

}
