package org.tuiken.monarchyback.model.nodes;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import java.time.LocalDate;
import static org.springframework.data.neo4j.core.schema.Relationship.Direction.*;

@Node("Reign")
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
public class ReignNode {
    @Id
    private String uuid;
    String title;
    private LocalDate start;
    private LocalDate end;
    private LocalDate coronation;
    private String country;
    @Relationship(value = "RULED_IN", direction = INCOMING)
    private MonarchNode monarch;
    @Relationship(value = "WAS_RULER", direction = INCOMING)
    private ThroneNode throne;
    @Relationship(value = "PREDECESSOR", direction = OUTGOING)
    private ReignNode predecessor;
    @Relationship(value = "PREDECESSOR", direction = INCOMING)
    private ReignNode successor;
}