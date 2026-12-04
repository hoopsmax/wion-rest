# wion-rest

[![API tests](https://github.com/hoopsmax/wion-rest/actions/workflows/api-tests.yml/badge.svg)](https://github.com/hoopsmax/wion-rest/actions/workflows/api-tests.yml)

API tests for the REST API of **Sprout**, a fictional plant-care app, written with **Java 25, REST Assured, JUnit 5 and AssertJ**.

Sprout is the demo app of [Wion-Pilot](https://github.com/hoopsmax/wion-pilot), an AI-assisted test automation platform that tests Sprout through the browser with Playwright. This repository tests the same app one level lower: it sends HTTP requests straight to the API and checks status codes, bodies and JSON schemas. All people and plants are made up.

## What is tested

| Test class | What it checks |
| --- | --- |
| `SessionTest` | `POST /api/session` gives a token and the signed-in user; a missing email or password is `400`; a wrong password and an unknown email are both `401` with the same message; `DELETE /api/session` ends that session only, and other sessions of the same person keep working. |
| `AuthTest` | Every endpoint, even an unknown one, is `401` without a token, with a token Sprout never gave out, and with the wrong scheme (`Basic` instead of `Bearer`). A delete without a token changes nothing. |
| `PlantValidationTest` | `POST` and `PUT /api/plants` reject each invalid field with `400` and exactly one message for that field (missing, empty, too long, wrong type, out of range, an impossible day like 2026-02-30). A rejected create stores nothing; a rejected edit changes nothing. A new plant needs a UUID; an edit needs a valid `baseVersion`. |
| `PlantLifecycleTest` | Create (`201`, version 1, who created it), the name is trimmed, sending the same new plant twice creates it once, list, edit (next version, who saved it), delete (`204`, also the second time), editing a deleted plant is `404`, an unknown address is `404`. |
| `ConflictTest` | Ben saves first; Ava's edit based on the old version is `409` with the latest copy (Ben's), and nothing is overwritten. An edit based on that latest copy is saved. A version from the future is a conflict too. |
| `MalformedBodyTest` | A body that is not valid JSON is `400` with a clear message, never a `500`; a JSON array instead of an object is treated as an empty plant. |

Every response that has a body is also checked against a JSON schema in [`src/test/resources/schemas`](src/test/resources/schemas): a plant, the plant list, a session, an error and a conflict.

## How the tests are built

- **Each test makes its own data.** It signs in itself, creates plants whose names start with `wion-test-`, and deletes them afterwards, even when it fails ([`TestPlants`](src/test/java/wionrest/support/TestPlants.java)). It never uses the seed plants and never resets the app.
- **All tests run in parallel**, in any order ([`junit-platform.properties`](src/test/resources/junit-platform.properties)), because no two tests share a plant or a session.
- **One place for each job:** the base URL and request setup in [`Sprout`](src/test/java/wionrest/support/Sprout.java), sign-in in [`Sessions`](src/test/java/wionrest/support/Sessions.java), request bodies in [`PlantBodies`](src/test/java/wionrest/support/PlantBodies.java), schemas in [`Schemas`](src/test/java/wionrest/support/Schemas.java).
- **A failing test explains itself:** REST Assured prints the request and the response, with the `Authorization` header hidden.

## Run it

You need Java 25, Maven 3.9 or newer, and Node.js to run Sprout.

1. Start Sprout from a clone of wion-pilot:

   ```bash
   git clone https://github.com/hoopsmax/wion-pilot.git
   cd wion-pilot
   npm ci
   npm run demo
   ```

   Sprout now runs at http://localhost:4600.

2. In this repository, run the tests:

   ```bash
   mvn test
   ```

   If Sprout runs somewhere else, say where:

   ```bash
   SPROUT_URL=http://localhost:4700 mvn test
   ```

The tests clean up after themselves. If a run is stopped halfway, some `wion-test-` plants may stay behind; `npm run demo:reset` in wion-pilot restores the seed data.

## CI

[`.github/workflows/api-tests.yml`](.github/workflows/api-tests.yml) runs on every pull request, on pushes to `main`, and once a week (a change in Sprout can break these tests without a change here). It:

1. checks out this repository and wion-pilot,
2. builds Sprout and starts it in test mode (`SPROUT_TEST_MODE=1`) on its own port, with a new data file,
3. runs `mvn test` on Java 25,
4. writes a summary table to the job page and keeps the JUnit XML reports as the `junit-report` artifact for 14 days.

## License

[MIT](LICENSE)
