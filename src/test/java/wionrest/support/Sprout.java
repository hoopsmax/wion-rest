package wionrest.support;

import static io.restassured.RestAssured.given;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/** Where Sprout runs, and the starting point of every request the tests send to it. */
public final class Sprout {

  /** Sprout's default port; CI points SPROUT_URL at a test-mode server instead. */
  public static final String BASE_URL = environmentOr("SPROUT_URL", "http://localhost:4600");

  private static final RequestSpecification BASE =
      new RequestSpecBuilder()
          .setBaseUri(BASE_URL)
          .setContentType(ContentType.JSON)
          .setAccept(ContentType.JSON)
          .setConfig(
              RestAssuredConfig.config()
                  .logConfig(
                      // A failing test prints its request and response, but never a session token.
                      LogConfig.logConfig()
                          .enableLoggingOfRequestAndResponseIfValidationFails()
                          .blacklistHeader("Authorization")))
          .build();

  private Sprout() {}

  /** A request without a session token. */
  public static RequestSpecification anonymous() {
    return given().spec(BASE);
  }

  /** A request on behalf of whoever holds this session token. */
  public static RequestSpecification as(String token) {
    return anonymous().header("Authorization", "Bearer " + token);
  }

  private static String environmentOr(String name, String fallback) {
    String value = System.getenv(name);
    return value == null || value.isBlank() ? fallback : value;
  }
}
