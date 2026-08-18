package org.tuiken.monarchyback.dal;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.ReactiveNeo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.graphql.data.GraphQlRepository;
import org.tuiken.monarchyback.model.nodes.ThroneFlatProjection;
import org.tuiken.monarchyback.model.nodes.ThroneNode;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@GraphQlRepository
public interface ThroneNodeRepository extends Neo4jRepository<ThroneNode, String>
{
    String LOAD_THRONE_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MERGE (a:Throne {uuid:row.id, country:row.country, name:replace(row.name, "|", ","), flagUrl:row.flagUrl, geography: row.geography, description:row.description})
            RETURN a
            """;

    @Query(LOAD_THRONE_QUERY)
    List<ThroneNode> loadThronesCsv(String filename);

    Optional<ThroneFlatProjection> findByCountry(String country);
}
