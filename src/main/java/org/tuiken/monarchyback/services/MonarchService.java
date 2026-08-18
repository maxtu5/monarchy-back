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
        // 1. Инициализируем базовый запрос. Мы НЕ пишем MATCH сразу, а собираем цепочку
        StringBuilder cypher = new StringBuilder();
        Map<String, Object> params = new HashMap<>();

        List<String> whereConditions = new ArrayList<>();

        boolean hasReignFilter = filter != null && filter.reigntime() != null;

        // СТРУКТУРИРУЕМ MATCH: Объединяем Монарха и его Правления в один проход графа
        if (hasReignFilter) {
            cypher.append("MATCH (m:Monarch)-[:RULED_IN]->(r:Reign)");
        } else {
            cypher.append("MATCH (m:Monarch)");
        }

        // 2. Текстовый поиск по имени
        if (filter != null && filter.search() != null && filter.search().name() != null) {
            whereConditions.add("toLower(m.name) CONTAINS toLower($searchName)");
            params.put("searchName", filter.search().name());
        }

        // 3. Фильтр по годам жизни
        if (filter != null && filter.lifetime() != null) {
            YearRange r = parseRange(filter.lifetime().range().from());
            YearRange r2 = parseRange(filter.lifetime().range().to());

            whereConditions.add("m.birth IS NOT NULL");

            if (r.from() != null) {
                whereConditions.add("toInteger(left(toString(m.birth),4)) >= $lifeFrom");
                params.put("lifeFrom", r.from());
            }
            if (r.to() != null) {
                whereConditions.add("toInteger(left(toString(m.birth),4)) <= $lifeTo");
                params.put("lifeTo", r.to());
            }
            if (r2 != null && r2.to() == null) {
                whereConditions.add("m.death IS NULL");
            }
        }

        // 4. Логика интервалов правления (ваши переменные 1792 и 1835)
        if (hasReignFilter) {
            YearRange rStart = parseRange(filter.reigntime().range().from());
            YearRange rEnd = parseRange(filter.reigntime().range().to());

            // Безопасно вытаскиваем года, зная что для "1792" и from, и to будут 1792
            Integer epochStart = (rStart.from() != null) ? rStart.from() : 0;
            Integer epochEnd = (rEnd.to() != null) ? rEnd.to() : 9999;

            params.put("epochStart", epochStart);
            params.put("epochEnd", epochEnd);

            // Интервальное правило пересечения:
            // Начало правления <= Конца эпохи (r.start <= 1835)
            whereConditions.add("toInteger(left(toString(r.start),4)) <= $epochEnd");

            // Конец правления >= Начала эпохи (r.end >= 1792 или r.end IS NULL)
            whereConditions.add("(r.end IS NULL OR toInteger(left(toString(r.end),4)) >= $epochStart)");
        }

        // Применяем ВСЕ условия в один единый блок WHERE
        if (!whereConditions.isEmpty()) {
            cypher.append(" WHERE ").append(String.join(" AND ", whereConditions));
        }

        // Если фильтровали по правлениям, схлопываем дубликаты монархов до вывода
        if (hasReignFilter) {
            cypher.append("\nWITH DISTINCT m");
        }

        // 5. Формируем финальный вывод и сортировку
        cypher.append("\nRETURN m");

        if (order != null) {
            switch (order) {
                case birth -> cypher.append(" ORDER BY m.birth");
                case name -> cypher.append(" ORDER BY m.name");
                case start -> cypher.append(" ORDER BY m.birth");
                case random -> cypher.append(" ORDER BY rand()");
            }
        }

        // Пагинация
        cypher.append(" SKIP ").append(skip).append(" LIMIT ").append(limit);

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
