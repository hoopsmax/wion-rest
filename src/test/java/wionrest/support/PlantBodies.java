package wionrest.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Request bodies for plants. They are plain maps, so a test can break one field on purpose (a
 * wrong type, a missing key) in a way a typed object would not allow.
 */
public final class PlantBodies {

  /** Every test plant's name starts with this, so leftovers are easy to spot and remove. */
  public static final String TEST_PREFIX = "wion-test-";

  private PlantBodies() {}

  /** A valid body for POST /api/plants, with a new id and a unique name. */
  public static Map<String, Object> newPlant() {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("id", UUID.randomUUID().toString());
    body.put("name", uniqueName());
    body.put("light", "bright-indirect");
    body.put("wateringIntervalDays", 7);
    body.put("lastWateredOn", "2026-11-20");
    return body;
  }

  /** A valid body for PUT /api/plants/{id}: the plant's current fields, based on its version. */
  public static Map<String, Object> editOf(Plant plant) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("baseVersion", plant.version());
    body.put("name", plant.name());
    body.put("light", plant.light());
    body.put("wateringIntervalDays", plant.wateringIntervalDays());
    body.put("lastWateredOn", plant.lastWateredOn());
    return body;
  }

  public static String uniqueName() {
    return TEST_PREFIX + UUID.randomUUID().toString().substring(0, 8);
  }
}
