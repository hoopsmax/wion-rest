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

@DisplayName("A plant's life: create, list, edit, delete")
class PlantLifecycleTest {

  @RegisterExtension final TestPlants plants = new TestPlants();

  @Test
  @DisplayName("a new plant is created (201) as version 1, with who created it")
  void create() {
    Map<String, Object> body = PlantBodies.newPlant();
    plants.track((String) body.get("id"));

    Plant plant =
        Sprout.as(plants.token())
            .body(body)
            .when()
            .post("/api/plants")
            .then()
            .statusCode(201)
            .body(Schemas.plant())
            .extract()
            .as(Plant.class);

    assertThat(plant.id()).isEqualTo(body.get("id"));
    assertThat(plant.name()).isEqualTo(body.get("name"));
    assertThat(plant.light()).isEqualTo(body.get("light"));
    assertThat(plant.wateringIntervalDays()).isEqualTo(body.get("wateringIntervalDays"));
    assertThat(plant.lastWateredOn()).isEqualTo(body.get("lastWateredOn"));
    assertThat(plant.version()).isEqualTo(1);
    assertThat(plant.updatedByName()).isEqualTo(Person.AVA.displayName);
  }

  @Test
  @DisplayName("the name is saved without spaces around it")
  void nameIsTrimmed() {
    Map<String, Object> body = PlantBodies.newPlant();
    String name = (String) body.get("name");
    body.put("name", "  " + name + "  ");

    assertThat(plants.create(body).name()).isEqualTo(name);
  }

  @Test
  @DisplayName("sending the same new plant twice creates it once")
  void createIsIdempotent() {
    Map<String, Object> body = PlantBodies.newPlant();
    Plant first = plants.create(body);

    body.put("name", PlantBodies.uniqueName());
    Plant second = plants.create(body);

    assertThat(second).isEqualTo(first);
    assertThat(plants.all()).filteredOn(plant -> plant.id().equals(first.id())).hasSize(1);
  }

  @Test
  @DisplayName("the list matches its schema and holds the new plant")
  void list() {
    Plant plant = plants.create();

    Sprout.as(plants.token())
        .when()
        .get("/api/plants")
        .then()
        .statusCode(200)
        .body(Schemas.plantList());

    assertThat(plants.all()).contains(plant);
  }

  @Test
  @DisplayName("an edit saves the new fields as the next version, with who saved it")
  void edit() {
    Plant plant = plants.create();
    Map<String, Object> edit = PlantBodies.editOf(plant);
    edit.put("light", "low");
    edit.put("wateringIntervalDays", 14);

    String ben = plants.signIn(Person.BEN);
    Plant edited =
        Sprout.as(ben)
            .body(edit)
            .when()
            .put("/api/plants/{id}", plant.id())
            .then()
            .statusCode(200)
            .body(Schemas.plant())
            .extract()
            .as(Plant.class);

    assertThat(edited.version()).isEqualTo(2);
    assertThat(edited.light()).isEqualTo("low");
    assertThat(edited.wateringIntervalDays()).isEqualTo(14);
    assertThat(edited.updatedByName()).isEqualTo(Person.BEN.displayName);
    assertThat(plants.find(plant.id())).contains(edited);
  }

  @Test
  @DisplayName("a deleted plant is gone; deleting it again is still 204")
  void delete() {
    Plant plant = plants.create();

    Sprout.as(plants.token()).when().delete("/api/plants/{id}", plant.id()).then().statusCode(204);
    assertThat(plants.find(plant.id())).isEmpty();

    // Deleting is idempotent, so a retry after a lost answer is safe.
    Sprout.as(plants.token()).when().delete("/api/plants/{id}", plant.id()).then().statusCode(204);
  }

  @Test
  @DisplayName("editing a plant that does not exist (any more) is 404")
  void editMissingPlant() {
    Plant plant = plants.create();
    Sprout.as(plants.token()).when().delete("/api/plants/{id}", plant.id()).then().statusCode(204);

    Sprout.as(plants.token())
        .body(PlantBodies.editOf(plant))
        .when()
        .put("/api/plants/{id}", plant.id())
        .then()
        .statusCode(404)
        .body(Schemas.error())
        .body("error.message", equalTo("This plant does not exist (any more)."));
  }

  @Test
  @DisplayName("an unknown API address is 404")
  void unknownEndpoint() {
    Sprout.as(plants.token())
        .when()
        .get("/api/no-such-endpoint")
        .then()
        .statusCode(404)
        .body(Schemas.error())
        .body("error.message", equalTo("No such API endpoint."));
  }
}
