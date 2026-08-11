package org.tuiken.monarchyback.dal;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.graphql.data.GraphQlRepository;
import org.tuiken.monarchyback.model.nodes.MonarchFlatProjection;
import org.tuiken.monarchyback.model.nodes.MonarchNode;

import java.util.List;
import java.util.Optional;

@GraphQlRepository
public interface MonarchNodeRepository extends Neo4jRepository<MonarchNode, String>
{

    String MONARCH_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MERGE  (m:Monarch {uuid:row.id, gender:row.gender, name:replace(row.name, "|", ","), status:row.status, url:row.url, description:replace(row.description, "|", ","), imageUrl:row.imageUrl, imageCaption:replace(row.imageCaption, "|", ",")})
            SET (CASE WHEN row.birth <> "" THEN m END).birth = date(row.birth)
            SET (CASE WHEN row.death <> "" THEN m END).death = date(row.death)
            RETURN m
            """;

    String FATHER_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MATCH (m:Monarch {uuid: row.parent})
            MATCH (c:Monarch {uuid: row.id})
            MERGE (m)-[:FATHER_OF]->(c)
            RETURN c
            """;

    String MOTHER_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MATCH (m:Monarch {uuid: row.parent})
            MATCH (c:Monarch {uuid: row.id})
            MERGE (m)-[:MOTHER_OF]->(c)
            RETURN c
            """;

    @Query(MONARCH_QUERY)
    List<MonarchNode> loadMonarchsCsv(String filename);

    @Query(FATHER_QUERY)
    List<MonarchNode> loadFathersCsv(String filename);

    @Query(MOTHER_QUERY)
    List<MonarchNode> loadMothersCsv(String filename);

    Optional<MonarchFlatProjection> findProjectedByUuid(String uuid);
}
