package wionrest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import io.restassured.http.Method;
import io.restassured.specification.RequestSpecification;
import java.util.UUID;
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

@DisplayName("Every API call needs a signed-in session")
class AuthTest {

  @RegisterExtension final TestPlants plants = new TestPlants();

  private static final String SOME_PLANT = "/api/plants/" + UUID.randomUUID();

  static Stream<Arguments> protectedEndpoints() {
    return Stream.of(
        Arguments.of(Method.GET, "/api/plants"),
        Arguments.of(Method.POST, "/api/plants"),
        Arguments.of(Method.PUT, SOME_PLANT),
        Arguments.of(Method.DELETE, SOME_PLANT),
        Arguments.of(Method.DELETE, "/api/session"),
        // The sign-in check comes first, so even a wrong address says "sign in", not "not found".
        Arguments.of(Method.GET, "/api/no-such-endpoint"));
  }

  @ParameterizedTest(name = "{0} {1}")
  @MethodSource("protectedEndpoints")
  @DisplayName("without a token: 401")
  void withoutToken(Method method, String path) {
    expectUnauthorized(Sprout.anonymous(), method, path);
  }

  @ParameterizedTest(name = "{0} {1}")
  @MethodSource("protectedEndpoints")
  @DisplayName("with a token Sprout never gave out: 401")
  void withUnknownToken(Method method, String path) {
    expectUnauthorized(Sprout.as(UUID.randomUUID().toString()), method, path);
  }

  @Test
  @DisplayName("with a real token in the wrong scheme (Basic, not Bearer): 401")
  void withWrongScheme() {
    RequestSpecification basic =
        Sprout.anonymous().header("Authorization", "Basic " + plants.token());
    expectUnauthorized(basic, Method.GET, "/api/plants");
  }

  @Test
  @DisplayName("a delete without a token changes nothing")
  void deleteWithoutTokenKeepsThePlant() {
    Plant plant = plants.create();

    Sprout.anonymous().when().delete("/api/plants/{id}", plant.id()).then().statusCode(401);

    assertThat(plants.find(plant.id())).contains(plant);
  }

  private static void expectUnauthorized(RequestSpecification request, Method method, String path) {
    if (method == Method.POST || method == Method.PUT) {
      // A valid body, so only the missing sign-in can be the reason for the answer.
      request.body(PlantBodies.newPlant());
    }
    request
        .when()
        .request(method, path)
        .then()
        .statusCode(401)
        .body(Schemas.error())
        .body("error.message", equalTo("Please sign in."));
  }
}
