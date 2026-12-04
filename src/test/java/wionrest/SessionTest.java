package wionrest;

import static org.hamcrest.Matchers.equalTo;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import wionrest.support.Person;
import wionrest.support.Schemas;
import wionrest.support.Sessions;
import wionrest.support.Sprout;

@DisplayName("Signing in and out: /api/session")
class SessionTest {

  @Test
  @DisplayName("the right email and password give a token and who signed in")
  void signInGivesTokenAndUser() {
    String token =
        Sprout.anonymous()
            .body(Person.AVA.signInBody())
            .when()
            .post("/api/session")
            .then()
            .statusCode(200)
            .body(Schemas.session())
            .body("user.name", equalTo(Person.AVA.displayName))
            .body("user.email", equalTo(Person.AVA.email))
            .extract()
            .path("token");

    Sessions.signOut(token);
  }

  static Stream<Arguments> incompleteSignIns() {
    return Stream.of(
        Arguments.of("an empty body", Map.of()),
        Arguments.of("no password", Map.of("email", Person.AVA.email)),
        Arguments.of("no email", Map.of("password", Person.AVA.password)),
        Arguments.of("an email that is not text", Map.of("email", 42, "password", "x")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("incompleteSignIns")
  @DisplayName("a sign-in without both fields is a bad request (400)")
  void signInNeedsBothFields(String description, Map<String, Object> body) {
    Sprout.anonymous()
        .body(body)
        .when()
        .post("/api/session")
        .then()
        .statusCode(400)
        .body(Schemas.error())
        .body("error.message", equalTo("Email and password are required."));
  }

  static Stream<Arguments> wrongSignIns() {
    return Stream.of(
        Arguments.of("a wrong password", Person.AVA.email, "not-her-password"),
        Arguments.of("an unknown email", "nobody@sprout.test", Person.AVA.password));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("wrongSignIns")
  @DisplayName("a wrong sign-in is unauthorized (401) and does not say which part was wrong")
  void wrongSignInIsUnauthorized(String description, String email, String password) {
    Sprout.anonymous()
        .body(Map.of("email", email, "password", password))
        .when()
        .post("/api/session")
        .then()
        .statusCode(401)
        .body(Schemas.error())
        .body("error.message", equalTo("Email or password is wrong."));
  }

  @Test
  @DisplayName("after signing out, the token no longer works")
  void signOutEndsTheSession() {
    String token = Sessions.signIn(Person.AVA);

    Sprout.as(token).when().delete("/api/session").then().statusCode(204);

    Sprout.as(token).when().get("/api/plants").then().statusCode(401);
  }

  @Test
  @DisplayName("signing out on one device keeps the other devices signed in")
  void signOutEndsOnlyThatSession() {
    String laptop = Sessions.signIn(Person.AVA);
    String phone = Sessions.signIn(Person.AVA);

    Sessions.signOut(laptop);

    Sprout.as(phone).when().get("/api/plants").then().statusCode(200);
    Sessions.signOut(phone);
  }
}
