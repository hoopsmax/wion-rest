package wionrest.support;

/** Signing in and out through the API. */
public final class Sessions {

  private Sessions() {}

  /** Signs in and returns a new session token; fails the test at once if sign-in does not work. */
  public static String signIn(Person person) {
    return Sprout.anonymous()
        .body(person.signInBody())
        .when()
        .post("/api/session")
        .then()
        .statusCode(200)
        .extract()
        .path("token");
  }

  public static void signOut(String token) {
    Sprout.as(token).when().delete("/api/session").then().statusCode(204);
  }
}
