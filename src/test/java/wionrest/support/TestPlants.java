package wionrest.support;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * The plants of one test. Register it as a non-static {@code @RegisterExtension} field: JUnit then
 * makes one per test, so tests running in parallel never share plants or sessions. After the test,
 * passed or failed, it deletes every plant it created or was told about, and signs everyone out.
 */
public final class TestPlants implements AfterEachCallback {

  private final Set<String> plantIds = ConcurrentHashMap.newKeySet();
  private final List<String> otherSessions = new CopyOnWriteArrayList<>();
  private String token;

  /** Ava's session for this test; signs in on first use. */
  public synchronized String token() {
    if (token == null) token = Sessions.signIn(Person.AVA);
    return token;
  }

  /** Another person's session for this test, for example to edit Ava's plant as Ben. */
  public String signIn(Person person) {
    String session = Sessions.signIn(person);
    otherSessions.add(session);
    return session;
  }

  /** Creates a valid test plant. */
  public Plant create() {
    return create(PlantBodies.newPlant());
  }

  /** Creates a plant from this body and checks that Sprout accepted it. */
  public Plant create(Map<String, Object> body) {
    track((String) body.get("id"));
    return Sprout.as(token())
        .body(body)
        .when()
        .post("/api/plants")
        .then()
        .statusCode(201)
        .extract()
        .as(Plant.class);
  }

  /** Deletes this plant after the test too: for plants a test creates with its own request. */
  public void track(String plantId) {
    plantIds.add(plantId);
  }

  public List<Plant> all() {
    return List.of(
        Sprout.as(token())
            .when()
            .get("/api/plants")
            .then()
            .statusCode(200)
            .extract()
            .as(Plant[].class));
  }

  public Optional<Plant> find(String plantId) {
    return all().stream().filter(plant -> plant.id().equals(plantId)).findFirst();
  }

  @Override
  public void afterEach(ExtensionContext context) {
    for (String plantId : plantIds) {
      Sprout.as(token()).when().delete("/api/plants/{id}", plantId).then().statusCode(204);
    }
    if (token != null) Sessions.signOut(token);
    otherSessions.forEach(Sessions::signOut);
  }
}
