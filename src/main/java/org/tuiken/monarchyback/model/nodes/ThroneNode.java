package org.tuiken.monarchyback.model.nodes;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import java.util.Set;
import static org.springframework.data.neo4j.core.schema.Relationship.Direction.*;

@Node("Throne")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ThroneNode {
    @Id
    private String uuid;
    private String name;
    private String country;
    private String flagUrl;
    private String geography;
    private String description;
    @Relationship(value = "WAS_RULER", direction = OUTGOING)
    private Set<ReignNode> reigns;
    @Relationship(value = "LATEST_REIGN", direction = OUTGOING)
    private ReignNode latestReign;
}
