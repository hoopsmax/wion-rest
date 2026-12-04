package wionrest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import wionrest.support.Person;
import wionrest.support.Plant;
import wionrest.support.PlantBodies;
import wionrest.support.Schemas;
import wionrest.support.Sprout;
import wionrest.support.TestPlants;

@DisplayName("Two people edit the same plant: the later edit gets a conflict (409)")
class ConflictTest {

  @RegisterExtension final TestPlants plants = new TestPlants();

  @Test
  @DisplayName("an edit based on an old version is refused and gets the latest copy")
  void staleEditGetsLatestCopy() {
    Plant original = plants.create();
    Plant bensVersion = save(plants.signIn(Person.BEN), original.id(), withInterval(original, 3));

    Map<String, Object> avasEdit = withInterval(original, 10);
    Plant latest =
        Sprout.as(plants.token())
            .body(avasEdit)
            .when()
            .put("/api/plants/{id}", original.id())
            .then()
            .statusCode(409)
            .body(Schemas.conflict())
            .body(
                "error.message",
                equalTo("Someone else changed this plant after you started editing."))
            .extract()
            .jsonPath()
            .getObject("latest", Plant.class);

    assertThat(latest).isEqualTo(bensVersion);
    assertThat(latest.updatedByName()).isEqualTo(Person.BEN.displayName);
    assertThat(plants.find(original.id())).contains(bensVersion);
  }

  @Test
  @DisplayName("an edit based on the latest copy (what the 409 sends) is saved")
  void editAfterConflictIsSaved() {
    Plant original = plants.create();
    Plant bensVersion = save(plants.signIn(Person.BEN), original.id(), withInterval(original, 3));

    Plant avasVersion = save(plants.token(), original.id(), withInterval(bensVersion, 10));

    assertThat(avasVersion.version()).isEqualTo(3);
    assertThat(avasVersion.wateringIntervalDays()).isEqualTo(10);
    assertThat(avasVersion.updatedByName()).isEqualTo(Person.AVA.displayName);
  }

  @Test
  @DisplayName("a version from the future is a conflict too")
  void futureVersionIsConflict() {
    Plant plant = plants.create();
    Map<String, Object> edit = PlantBodies.editOf(plant);
    edit.put("baseVersion", plant.version() + 5);

    Sprout.as(plants.token())
        .body(edit)
        .when()
        .put("/api/plants/{id}", plant.id())
        .then()
        .statusCode(409)
        .body(Schemas.conflict())
        .body("latest.version", equalTo(plant.version()));
  }

  private static Map<String, Object> withInterval(Plant plant, int days) {
    Map<String, Object> edit = PlantBodies.editOf(plant);
    edit.put("wateringIntervalDays", days);
    return edit;
  }

  private static Plant save(String token, String plantId, Map<String, Object> edit) {
    return Sprout.as(token)
        .body(edit)
        .when()
        .put("/api/plants/{id}", plantId)
        .then()
        .statusCode(200)
        .extract()
        .as(Plant.class);
  }
}
