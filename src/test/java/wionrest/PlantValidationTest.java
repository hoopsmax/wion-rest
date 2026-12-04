package wionrest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import wionrest.support.Plant;
import wionrest.support.PlantBodies;
import wionrest.support.Schemas;
import wionrest.support.Sprout;
import wionrest.support.TestPlants;

@DisplayName("Sprout rejects plants with invalid fields (400), one message per field")
class PlantValidationTest {

  @RegisterExtension final TestPlants plants = new TestPlants();

  /** Marks a field that the request leaves out completely. */
  private static final Object MISSING =
      new Object() {
        @Override
        public String toString() {
          return "(missing)";
        }
      };

  static Stream<Arguments> invalidFields() {
    return Stream.of(
        Arguments.of("name", MISSING),
        Arguments.of("name", ""),
        Arguments.of("name", "   "),
        Arguments.of("name", "x".repeat(61)),
        Arguments.of("name", 7),
        Arguments.of("light", MISSING),
        Arguments.of("light", "sunny"),
        Arguments.of("wateringIntervalDays", MISSING),
        Arguments.of("wateringIntervalDays", 0),
        Arguments.of("wateringIntervalDays", 61),
        Arguments.of("wateringIntervalDays", 2.5),
        Arguments.of("wateringIntervalDays", "3"),
        Arguments.of("lastWateredOn", MISSING),
        Arguments.of("lastWateredOn", "20/11/2026"),
        Arguments.of("lastWateredOn", "2026-02-30"));
  }

  @ParameterizedTest(name = "{0} = {1}")
  @MethodSource("invalidFields")
  @DisplayName("a new plant with one invalid field is not created")
  void createWithInvalidField(String field, Object value) {
    Map<String, Object> body = withField(PlantBodies.newPlant(), field, value);
    String id = (String) body.get("id");
    plants.track(id);

    Sprout.as(plants.token())
        .body(body)
        .when()
        .post("/api/plants")
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.message", equalTo("Some fields are not valid."))
        .body("error.fields", aMapWithSize(1))
        .body("error.fields", hasKey(field));

    assertThat(plants.find(id)).isEmpty();
  }

  @ParameterizedTest(name = "{0} = {1}")
  @MethodSource("invalidFields")
  @DisplayName("an edit with one invalid field changes nothing")
  void editWithInvalidField(String field, Object value) {
    Plant plant = plants.create();

    Sprout.as(plants.token())
        .body(withField(PlantBodies.editOf(plant), field, value))
        .when()
        .put("/api/plants/{id}", plant.id())
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.fields", aMapWithSize(1))
        .body("error.fields", hasKey(field));

    assertThat(plants.find(plant.id())).contains(plant);
  }

  @Test
  @DisplayName("an empty plant gets a message for each of its four fields")
  void everyFieldGetsItsOwnMessage() {
    Map<String, Object> body = PlantBodies.newPlant();
    body.keySet().retainAll(Set.of("id"));
    plants.track((String) body.get("id"));

    Sprout.as(plants.token())
        .body(body)
        .when()
        .post("/api/plants")
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.fields.name", equalTo("Name is required."))
        .body("error.fields.light", equalTo("Choose a light level from the list."))
        .body(
            "error.fields.wateringIntervalDays",
            equalTo("Watering interval must be a whole number from 1 to 60 days."))
        .body("error.fields.lastWateredOn", equalTo("Last watered must be a day like 2026-06-15."));
  }

  static Stream<Arguments> invalidIds() {
    return Stream.of(Arguments.of(MISSING), Arguments.of("plant-1"), Arguments.of(12345));
  }

  @ParameterizedTest(name = "id = {0}")
  @MethodSource("invalidIds")
  @DisplayName("a new plant needs an id in UUID format")
  void createNeedsUuid(Object id) {
    Sprout.as(plants.token())
        .body(withField(PlantBodies.newPlant(), "id", id))
        .when()
        .post("/api/plants")
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.message", equalTo("A new plant needs an id in UUID format."));
  }

  static Stream<Arguments> invalidBaseVersions() {
    return Stream.of(
        Arguments.of(MISSING), Arguments.of(0), Arguments.of(1.5), Arguments.of("1"));
  }

  @ParameterizedTest(name = "baseVersion = {0}")
  @MethodSource("invalidBaseVersions")
  @DisplayName("an edit needs the version it started from")
  void editNeedsBaseVersion(Object baseVersion) {
    Plant plant = plants.create();

    Sprout.as(plants.token())
        .body(withField(PlantBodies.editOf(plant), "baseVersion", baseVersion))
        .when()
        .put("/api/plants/{id}", plant.id())
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body(
            "error.message",
            equalTo("An edit needs baseVersion: the version the edit started from."));

    assertThat(plants.find(plant.id())).contains(plant);
  }

  /** The body with one field set to this value, or left out for {@link #MISSING}. */
  private static Map<String, Object> withField(
      Map<String, Object> body, String field, Object value) {
    if (value == MISSING) {
      body.remove(field);
    } else {
      body.put(field, value);
    }
    return body;
  }
}
