package wionrest.support;

import io.restassured.module.jsv.JsonSchemaValidator;
import org.hamcrest.Matcher;

/** The JSON schemas in src/test/resources/schemas, as matchers for a response body. */
public final class Schemas {

  private Schemas() {}

  public static Matcher<?> plant() {
    return named("plant");
  }

  public static Matcher<?> plantList() {
    return named("plant-list");
  }

  public static Matcher<?> session() {
    return named("session");
  }

  public static Matcher<?> error() {
    return named("error");
  }

  public static Matcher<?> conflict() {
    return named("conflict");
  }

  private static Matcher<?> named(String name) {
    return JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/" + name + ".json");
  }
}
