package org.tuiken.monarchyback.dal;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.graphql.data.GraphQlRepository;
import org.tuiken.monarchyback.model.nodes.ReignNode;

import java.util.List;

@GraphQlRepository
public interface ReignNodeRepository extends Neo4jRepository<ReignNode, String>
{

    String LOAD_REIGNS_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MATCH (m:Monarch {uuid: row.monarchId})
            MATCH (t:Throne {country: row.country})
            CREATE (m)-[:RULED_IN]->(r:Reign {title:replace(row.title, "|", ","), country:row.country, uuid: row.reignId})<-[:WAS_RULER]-(t)
            SET (CASE WHEN row.start <> "" THEN r END).start = date(row.start)
            SET (CASE WHEN row.end <> "" THEN r END).end = date(row.end)
            SET (CASE WHEN row.coronation <> "" THEN r END).coronation = date(row.coronation)
            RETURN r                  
            """;

    String LOAD_PREDECESSORS_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MATCH (r:Reign {uuid: row.reignId})
            MATCH (p:Reign {uuid: row.predecessorId})
            CREATE (r)-[:PREDECESSOR]->(p)
            RETURN r                  
            """;

    String LOAD_FIRST_REIGNS_QUERY = """
            LOAD CSV WITH HEADERS FROM $filename AS row
            MATCH (r:Reign {uuid: row.reignId})
            MATCH (t:Throne {uuid: row.throneId})
            CREATE (t)-[:LATEST_REIGN]->(r)
            RETURN r                  
            """;

    @Query(LOAD_REIGNS_QUERY)
    List<ReignNode> loadReignsCsv(String filename);

    @Query(LOAD_PREDECESSORS_QUERY)
    List<ReignNode> loadPredecessorsCsv(String filename);

    @Query(LOAD_FIRST_REIGNS_QUERY)
    List<ReignNode> loadFirstReignsCsv(String filename);

}
