package wionrest.support;

import java.util.Map;

/** The two made-up people in Sprout's seed data. Their passwords are public demo values. */
public enum Person {
  AVA("Ava", "ava@sprout.test", "sprout-ava"),
  BEN("Ben", "ben@sprout.test", "sprout-ben");

  public final String displayName;
  public final String email;
  public final String password;

  Person(String displayName, String email, String password) {
    this.displayName = displayName;
    this.email = email;
    this.password = password;
  }

  /** The body of a sign-in request for this person. */
  public Map<String, Object> signInBody() {
    return Map.of("email", email, "password", password);
  }
}
