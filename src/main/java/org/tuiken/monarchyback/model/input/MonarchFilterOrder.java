package org.tuiken.monarchyback.model.input;

public class MonarchFilterOrder {

    public record RangeFilter(String from, String to) { }

    public record LifetimeFilter(RangeFilter range) { }

    public record ReignTimeFilter(RangeFilter range) { }

    public record SearchFilter(String name) { }

    public record MonarchFilter(
            LifetimeFilter lifetime,
            ReignTimeFilter reigntime,
            SearchFilter search
    ) { }

    public enum MonarchOrder {
        birth,
        start,
        name,
        random
    }
}
