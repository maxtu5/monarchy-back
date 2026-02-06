package org.tuiken.monarchyback.neo4j;

import org.neo4j.driver.types.Node;
import org.tuiken.monarchyback.model.enums.Gender;
import org.tuiken.monarchyback.model.enums.PersonStatus;
import org.tuiken.monarchyback.model.nodes.MonarchNode;
import org.tuiken.monarchyback.model.nodes.ReignNode;

import java.time.LocalDate;

public class NodeMapper {

    public static MonarchNode buildMonarchNode(Node node) {
        MonarchNode m = new MonarchNode();

        // Scalars
        m.setUuid(getString(node, "uuid"));
        m.setUrl(getString(node, "url"));
        m.setName(getString(node, "name"));
        m.setDescription(getString(node, "description"));
        m.setUrl(getString(node, "url"));

        // Enums
        m.setGender(getEnum(node, "gender", Gender.class));
        m.setStatus(getEnum(node, "status", PersonStatus.class));

        // Dates
        m.setBirth(getDate(node, "birth"));
        m.setDeath(getDate(node, "death"));

        // Images
        m.setImageUrl(getString(node, "imageUrl"));
        m.setImageCaption(getString(node, "imageCaption"));

        m.setMother(null);
        m.setFather(null);
        m.setPaternalChildren(null);
        m.setMaternalChildren(null);
        m.setReigns(null);
        return m;
    }

    public static ReignNode buildReignNode(Node node) {
        ReignNode r = new ReignNode();

        r.setUuid(getString(node, "uuid"));
        r.setStart(getDate(node, "start"));
        r.setEnd(getDate(node, "end"));
        r.setTitle(getString(node, "title"));
        r.setCountry(getString(node, "country"));
        r.setCoronation(getDate(node, "coronation"));
        r.setThrone(null);
        r.setPredecessor(null);
        r.setSuccessor(null);
        return r;
    }

    private static String getString(Node node, String key) {
        return node.containsKey(key) && !node.get(key).isNull()
                ? node.get(key).asString()
                : null;
    }

    private static LocalDate getDate(Node node, String key) {
        return node.containsKey(key) && !node.get(key).isNull()
                ? node.get(key).asLocalDate()
                : null;
    }

    private static <T extends Enum<T>> T getEnum(Node node, String key, Class<T> type) {
        if (!node.containsKey(key) || node.get(key).isNull()) {
            return null;
        }
        try {
            return Enum.valueOf(type, node.get(key).asString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
