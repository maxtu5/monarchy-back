package org.tuiken.monarchyback.model.nodes;

import lombok.*;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.tuiken.monarchyback.model.enums.Gender;
import org.tuiken.monarchyback.model.enums.PersonStatus;
import java.time.LocalDate;
import java.util.Set;

import static org.springframework.data.neo4j.core.schema.Relationship.Direction.*;

@Node("Monarch")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class MonarchNode {
    @Id
    @EqualsAndHashCode.Include
    private String uuid;
    private String url;
    private String name;
    private String description;
    private Gender gender;
    private LocalDate birth;
    private LocalDate death;
    private PersonStatus status;
    private String imageUrl;
    private String imageCaption;

    @Relationship(value = "RULED_IN", direction = OUTGOING)
    private Set<ReignNode> reigns;

    @Relationship(value = "FATHER_OF", direction = INCOMING)
    private MonarchNode father;

    @Relationship(value = "MOTHER_OF", direction = INCOMING)
    private MonarchNode mother;

    @Relationship(value = "FATHER_OF", direction = OUTGOING)
    private Set<MonarchNode> paternalChildren;

    @Relationship(value = "MOTHER_OF", direction = OUTGOING)
    private Set<MonarchNode> maternalChildren;
}
