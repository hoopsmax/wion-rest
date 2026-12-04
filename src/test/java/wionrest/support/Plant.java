package wionrest.support;

/** A plant as Sprout returns it. */
public record Plant(
    String id,
    String name,
    String light,
    int wateringIntervalDays,
    String lastWateredOn,
    int version,
    String updatedAt,
    String updatedBy,
    String updatedByName) {}
