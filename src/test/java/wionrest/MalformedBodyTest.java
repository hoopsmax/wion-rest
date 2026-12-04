package wionrest;

import static org.hamcrest.Matchers.equalTo;

import io.restassured.http.Method;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import wionrest.support.Schemas;
import wionrest.support.Sprout;
import wionrest.support.TestPlants;

@DisplayName("A body that is not JSON is a bad request (400)")
class MalformedBodyTest {

  @RegisterExtension final TestPlants plants = new TestPlants();

  static Stream<Arguments> endpointsWithBody() {
    return Stream.of(
        Arguments.of(Method.POST, "/api/session"),
        Arguments.of(Method.POST, "/api/plants"),
        Arguments.of(Method.PUT, "/api/plants/" + UUID.randomUUID()));
  }

  @ParameterizedTest(name = "{0} {1}")
  @MethodSource("endpointsWithBody")
  @DisplayName("broken JSON gets a clear message, not a server error")
  void brokenJson(Method method, String path) {
    Sprout.as(plants.token())
        .body("{\"name\": \"wion-test-broken\",")
        .when()
        .request(method, path)
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.message", equalTo("The request body is not valid JSON."));
  }

  @Test
  @DisplayName("JSON that is not an object (an array) is read as an empty plant")
  void arrayInsteadOfObject() {
    Sprout.as(plants.token())
        .body("[]")
        .when()
        .post("/api/plants")
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.message", equalTo("A new plant needs an id in UUID format."));
  }
}
