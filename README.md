# SauceDemo Selenium Automation Framework

A production-style UI automation framework for the [SauceDemo](https://www.saucedemo.com/) web
application, built with Java 25, Selenium WebDriver 4, Maven and TestNG, following the Page Object
Model and reporting through Allure.

The suite covers the authentication surface end to end: successful login, rejected credentials,
locked accounts, password masking, logout and protection of authenticated pages.

---

## 1. Overview

| Item | Value |
| --- | --- |
| Application under test | https://www.saucedemo.com/ |
| Language | Java 25 (JDK 25 LTS) |
| Build tool | Apache Maven 3.10.2 |
| Browser automation | Selenium WebDriver 4.54.0 (driver binaries resolved by Selenium Manager) |
| Test framework | TestNG 7.12.0 |
| Reporting | Allure 2.35.6 + Maven Surefire reports |
| Logging | SLF4J 2.0.20 + Logback 1.5.38 |
| Browsers | Chrome / Chromium, Firefox, Edge |
| Test count | 10 (1 data-driven method covers 5 of them) |

### Design goals

- **No fixed sleeps.** Every synchronisation point is an explicit, condition-based wait.
- **No retries.** A failing test is reported as a failure. Retries hide defects and are therefore
  deliberately absent.
- **No credentials in source control.** The password is supplied at runtime; the data file
  references credentials by token, never by value. Page-object methods that accept the password are
  deliberately **not** annotated with `@Step`, because Allure records `@Step` arguments as report
  parameters and would otherwise publish the credential in `allure-results`.
- **Thread-safe by construction.** Drivers live in a `ThreadLocal`, so the same suite runs serially
  or in parallel without modification.
- **Diagnosable failures.** Every failure produces a screenshot, the page source and the current
  URL, attached to the Allure report.

---

## 2. Architecture

```
┌──────────────────────────────────────────────────────────────────────┐
│ TEST LAYER            com.qa.saucedemo.tests                         │
│   BaseTest · LoginTest · LogoutTest · AccessControlTest              │
│   TestNG annotations, assertions, data-driven scenarios              │
├──────────────────────────────────────────────────────────────────────┤
│ PAGE OBJECT LAYER     com.qa.saucedemo.pages                         │
│   BasePage · LoginPage · InventoryPage                               │
│   pages.components.MenuComponent  (page component model)             │
│   Locators and user-intent methods only — no assertions              │
├──────────────────────────────────────────────────────────────────────┤
│ DRIVER LAYER          com.qa.saucedemo.driver                        │
│   DriverFactory (browser strategy) · DriverManager (ThreadLocal)     │
│   BrowserType                                                        │
├──────────────────────────────────────────────────────────────────────┤
│ SUPPORT LAYER         com.qa.saucedemo.utils / .config / .reporting  │
│   ConfigManager · WaitUtils · ElementActions · ScreenshotUtils       │
│   TestDataLoader · AllureEnvironmentWriter                           │
├──────────────────────────────────────────────────────────────────────┤
│ CROSS-CUTTING         com.qa.saucedemo.listeners                     │
│   TestListener (logging + failure evidence) · logback.xml            │
└──────────────────────────────────────────────────────────────────────┘
```

### Key classes

| Class | Responsibility |
| --- | --- |
| `ConfigManager` | Single source of configuration. Resolves system property → environment variable → `config.properties`, so CI can override anything without touching files. Immutable, thread safe. |
| `DriverFactory` | Creates the driver for the configured browser, applies headless mode, binary path, extra arguments and timeouts. Implicit wait is set to `ZERO` on purpose. |
| `DriverManager` | Owns the driver lifecycle per thread (`ThreadLocal`), guarantees `quit()` and removes the thread-local reference to prevent driver leaks. |
| `WaitUtils` | The only place in the framework where a wait exists. Lambda-based `FluentWait` conditions (`visible`, `clickable`, `present`, `invisible`, `urlContains`, `attributeEquals`) with a 250 ms polling interval. |
| `ElementActions` | Wait-aware click/type/text/attribute helpers shared by page objects. |
| `BasePage` | Shared page vocabulary (`openUrl`, `click`, `type`, `text`, `attribute`, `isDisplayed`) plus the `isLoaded()` contract. |
| `LoginPage`, `InventoryPage` | Page objects. Public methods return page objects, so tests read as user journeys. |
| `MenuComponent` | Component object for the navigation menu that appears on every authenticated page. |
| `TestDataLoader` | Reads CSV test data from the classpath. Performs I/O only; credential resolution happens in the test layer. |
| `ScreenshotUtils` | Captures PNG evidence to `target/screenshots` and attaches it to Allure. |
| `TestListener` | TestNG listener: uniform logging, pass/fail/skip reporting, and failure evidence (screenshot, page source, URL). |
| `AllureEnvironmentWriter` | Writes `environment.properties` so the report shows environment, browser and runtime. |

### Why these choices

- **Page Object Model with a component layer.** `MenuComponent` is shared by every authenticated
  page; modelling it as a component avoids duplicating the same locators in several page objects.
- **Plain `By` locators instead of `PageFactory`.** `PageFactory` proxies hide when a lookup
  happens and interact badly with stale elements. Explicit `By` plus `WaitUtils` is more verbose and
  far easier to diagnose.
- **`FluentWait` with lambdas rather than `ExpectedConditions`.** `ExpectedConditions` has been
  marked deprecated in recent Selenium 4 releases. Lambda conditions also retry stale elements
  transparently.
- **TestNG listener instead of per-test try/catch.** Failure evidence is produced in one place, so
  no test can forget it.
- **AspectJ load-time weaving** is enabled so Allure `@Step` annotations on page objects become real
  report steps (`Log in as 'standard_user'` with nested sub-steps).

---

## 3. Project structure

```
.
├── pom.xml
├── README.md
├── .gitignore
├── scripts
│   ├── upload-test-results.sh        # optional Datadog upload (no-op without a key)
│   └── upload-test-results.ps1       # PowerShell equivalent
└── src
    ├── main
    │   ├── java/com/qa/saucedemo
    │   │   ├── config/ConfigManager.java
    │   │   ├── driver/{BrowserType,DriverFactory,DriverManager}.java
    │   │   ├── pages/{BasePage,LoginPage,InventoryPage}.java
    │   │   ├── pages/components/MenuComponent.java
    │   │   ├── reporting/AllureEnvironmentWriter.java
    │   │   └── utils/{ElementActions,ScreenshotUtils,TestDataLoader,WaitUtils}.java
    │   └── resources
    │       ├── config.properties
    │       └── logback.xml
    └── test
        ├── java/com/qa/saucedemo
        │   ├── listeners/TestListener.java
        │   └── tests/{BaseTest,LoginTest,LogoutTest,AccessControlTest}.java
        └── resources
            ├── testng.xml              # serial suite (default)
            ├── testng-parallel.xml     # parallel suite
            └── testdata/login-negative.csv
```

Page objects, driver management and utilities live in `src/main/java` because they are
production-shaped code with no TestNG dependency. Only the tests and the TestNG listener live in
`src/test/java`. This keeps the dependency direction clean and makes the page layer reusable by a
future API test module.

---

## 4. Test coverage

| ID | Scenario | Test class | How it is executed |
| --- | --- | --- | --- |
| TC-01 | Successful login with valid credentials | `LoginTest` | `successfulLoginWithValidCredentials` |
| TC-02 | Invalid username | `LoginTest` | `loginIsRejectedForInvalidCredentials` (row `invalid_username`) |
| TC-03 | Invalid password | `LoginTest` | `loginIsRejectedForInvalidCredentials` (row `invalid_password`) |
| TC-04 | Empty username | `LoginTest` | `loginIsRejectedForInvalidCredentials` (row `empty_username`) |
| TC-05 | Empty password | `LoginTest` | `loginIsRejectedForInvalidCredentials` (row `empty_password`) |
| TC-06 | Both fields empty | `LoginTest` | `loginIsRejectedForInvalidCredentials` (row `both_fields_empty`) |
| TC-07 | Locked-out user | `LoginTest` | `lockedOutUserCannotLogIn` |
| TC-08 | Password masking | `LoginTest` | `passwordFieldMasksEnteredPassword` |
| TC-09 | Successful logout | `LogoutTest` | `userCanLogOutAndSessionIsTerminated` |
| TC-10 | Unauthenticated access to a protected page | `AccessControlTest` | `unauthenticatedUserIsRedirectedToLogin` |

TC-02 to TC-06 are one data-driven TestNG method. The scenario matrix lives in
`src/test/resources/testdata/login-negative.csv`, so adding a negative case is a one-line data
change rather than new Java code. TestNG reports each row as a separate invocation, and Allure
shows the `scenario` parameter on each one.

### Assertions that carry weight

- Successful login asserts URL, page heading **and** product count — not merely that a page loaded.
- Negative login asserts the exact validation message **and** that the browser did not navigate away
  from the login page.
- Logout asserts the user is returned to the login page.
- Protected-page access asserts both the redirect target and the explanatory message.
- Password masking asserts the field type is `password` and attaches a screenshot as visual
  evidence.

---

## 5. Prerequisites

- JDK 25 (`java -version` must report 25.x)
- Maven 3.9+ (verified with 3.10.2)
- One of: Chrome/Chromium, Firefox, or Microsoft Edge
- Network access to `https://www.saucedemo.com` and to Maven Central (first run downloads
  dependencies and, via Selenium Manager, the matching driver binary)

No driver binaries need to be installed manually: Selenium 4.6+ resolves them automatically.

---

## 6. Setup

```bash
git clone <repository-url>
cd AI-Agent-QA-Evaluation
```

### Provide the test password

The password is **not** stored in this repository. Export it for the shell session:

```bash
export TEST_PASSWORD=<password>
```

On Windows PowerShell:

```powershell
$env:TEST_PASSWORD = "<password>"
```

> The SauceDemo demo password is published on the application's own login page. Even so, the
> framework treats it as a runtime secret so that the same pattern works unchanged for a real
> application.

If the variable is missing the suite fails immediately with an explicit message rather than
silently skipping tests:

```
IllegalStateException: Test password is not configured.
Set the TEST_PASSWORD environment variable or pass -Dtest.password=<value>.
```

### If the browser is not on the default path

```bash
mvn test -Dbrowser.chrome.binary=/usr/bin/chromium
mvn test -Dbrowser.firefox.binary=/usr/bin/firefox
mvn test -Dbrowser.edge.binary=/usr/bin/microsoft-edge-stable
```

---

## 7. Configuration reference

Every key can be supplied as a system property (`-Dkey=value`) or as an environment variable
(uppercase, dots replaced by underscores), and falls back to `src/main/resources/config.properties`.

| Key | Environment variable | Default | Description |
| --- | --- | --- | --- |
| `base.url` | `BASE_URL` | `https://www.saucedemo.com` | Application base URL |
| `browser` | `BROWSER` | `chrome` | `chrome`, `firefox` or `edge` |
| `headless` | `HEADLESS` | `true` | Run without a visible window |
| `explicit.wait.timeout.seconds` | `EXPLICIT_WAIT_TIMEOUT_SECONDS` | `15` | Explicit wait timeout |
| `page.load.timeout.seconds` | `PAGE_LOAD_TIMEOUT_SECONDS` | `45` | Page load timeout |
| `user.standard` | `USER_STANDARD` | `standard_user` | Valid demo account |
| `user.locked.out` | `USER_LOCKED_OUT` | `locked_out_user` | Locked demo account |
| `test.password` | `TEST_PASSWORD` | `secret_sauce` | Demo password published by SauceDemo; override for other environments |
| `browser.no.sandbox` | `BROWSER_NO_SANDBOX` | `false` | Adds `--no-sandbox`; applied automatically when running as root |
| `browser.arguments` | `BROWSER_ARGUMENTS` | *(empty)* | Extra comma-separated browser switches |
| `browser.chrome.binary` | `BROWSER_CHROME_BINARY` | *(empty)* | Explicit Chrome/Chromium binary |
| `browser.firefox.binary` | `BROWSER_FIREFOX_BINARY` | *(empty)* | Explicit Firefox binary |
| `browser.edge.binary` | `BROWSER_EDGE_BINARY` | *(empty)* | Explicit Edge binary |

---

## 8. Execution

```bash
# Default: Chrome, headless, serial suite
mvn clean test

# Firefox
mvn test -Dbrowser=firefox

# Edge
mvn test -Dbrowser=edge

# Visible browser (requires a display server)
mvn test -Dheadless=false

# Parallel execution (3 TestNG worker threads)
mvn test -Dsuite.file=src/test/resources/testng-parallel.xml

# Any other suite file
mvn test -Dsuite.file=/path/to/custom-suite.xml
```

### Parallel execution

`testng-parallel.xml` runs methods with `parallel="methods" thread-count="3"`. This is safe because:

1. `DriverManager` stores the driver in a `ThreadLocal` — one driver per executing thread.
2. `BaseTest` creates and quits a driver per test method.
3. Page objects are instantiated per test and hold no shared mutable state.
4. `ConfigManager` is immutable; the Allure listener captures evidence from the driver bound to the
   failing thread.

Parallel execution was verified on Chrome: 10 tests across 3 TestNG worker threads, 10 drivers, all
passing.

---

## 9. Reporting

Three complementary outputs are produced under `target/`:

| Output | Location | Contents |
| --- | --- | --- |
| Allure results (raw) | `target/allure-results` | JSON results, attachments, `environment.properties` |
| Allure HTML report | `target/site/allure-maven-plugin` | Interactive report with steps, parameters, severity and attachments |
| Surefire / TestNG reports | `target/surefire-reports` | XML + HTML execution summary |
| Screenshots | `target/screenshots` | PNG evidence captured during execution |
| Logs | `target/logs/automation.log` | Thread-tagged execution log, rolled daily, 7-day history |

Generate and open the Allure report:

```bash
mvn test          # produces target/allure-results
mvn allure:report # generates target/site/allure-maven-plugin/index.html
mvn allure:serve  # generates and serves the report, opening a browser
```

If the Allure CLI is installed locally you can also run:

```bash
allure serve target/allure-results
```

### What a failure looks like

On failure the `TestListener` attaches, before the browser is closed:

- a PNG screenshot of the current viewport,
- the full page source,
- the current URL,
- the assertion message and stack trace.

Evidence is captured from `IInvokedMethodListener.afterInvocation`, not from `onTestFailure`.
Allure closes the test case inside its own success/failure callback, and TestNG delivers that
callback before `onTestFailure` reaches this listener, so attaching there produces the warning
`Could not add attachment: no test is running` and leaves an orphaned file that the report never
references. `afterInvocation` runs while the test case is still open.

Verified with a failing run: each failed test carries the three attachments and the run logs no
`no test is running` warning.

### Publishing results to Datadog (optional)

`scripts/upload-test-results.sh` uploads the Surefire JUnit XML to Datadog Test Optimization
(CI Visibility). It is optional and safe to call unconditionally: without an API key, without
reports, or without Node.js it prints the reason it skipped and exits 0, so a build never fails
because Datadog is unavailable.

```bash
export DATADOG_API_KEY=<api-key>     # a real secret: never commit it
export DD_SITE=datadoghq.com         # or datadoghq.eu, us3/us5.datadoghq.com
export DD_ENV=ci                     # or local

scripts/upload-test-results.sh
```

On Windows: `powershell -File scripts\upload-test-results.ps1`

| Variable | Default | Purpose |
| --- | --- | --- |
| `DATADOG_API_KEY` (or `DD_API_KEY`) | — | Required to upload; the script skips without it |
| `DD_SITE` | `datadoghq.com` | Datadog site |
| `DD_ENV` | `local` | Environment the run is reported under |
| `DD_SERVICE` | `saucedemo-tests` | Service name shown in Datadog |
| `DD_TAGS` | — | Extra tags, e.g. `browser:chrome,team:qa` |
| `REPORTS_DIR` | `target/surefire-reports` | Where the XML lives |
| `DRY_RUN=1` | off | Validate the upload without sending anything |
| `STRICT=1` | off | Exit non-zero when the upload fails |

Only `TEST-*.xml` is uploaded. Surefire also writes `testng-results.xml`, which is TestNG's own
format rather than JUnit and is rejected by the uploader. Requires Node.js for the `datadog-ci`
CLI, resolved from `PATH` and otherwise through `npx`.

---

## 10. Verified execution results

Environment used for verification:

- Debian GNU/Linux 13 (x86_64), containerised
- Eclipse Temurin JDK 25.0.5.1+2
- Apache Maven 3.10.2
- Chromium 156, Mozilla Firefox 162.0, Microsoft Edge 158.0.4370.61

| Run | Browser | Mode | Result | Duration |
| --- | --- | --- | --- | --- |
| 1 | Chromium 156 | Headless, serial | **10 passed, 0 failed, 0 skipped** | 13.3 s |
| 2 | Chromium 156 | Headless, parallel (3 threads) | **10 passed, 0 failed, 0 skipped** | 10.2 s |
| 3 | Firefox 162 | Headless, serial | **10 passed, 0 failed, 0 skipped** | 29.6 s |
| 4 | Edge 158 | Headless, serial | **10 passed, 0 failed, 0 skipped** | 13.0 s |
| 5 | Chromium 156 | No `TEST_PASSWORD` (failure-path check) | 6 failed, **3 attachments linked per failure**, 0 `no test is running` warnings | 13.0 s |

The Allure report generated from run 1 reports `10 passed / 0 failed / 0 broken / 0 skipped`.

Run 5 is deliberate: without the password, the six tests that need a real credential fail, which
exercises the failure-evidence path. Verification parses each `*-result.json` and asserts 3 linked
attachments — counting files in `allure-results` is not sufficient, because an attachment that
Allure rejects is still written to disk as an orphan.

---

## 11. Troubleshooting

| Symptom | Cause | Resolution |
| --- | --- | --- |
| `Test password is not configured` | `TEST_PASSWORD` not set | `export TEST_PASSWORD=<password>` or pass `-Dtest.password=...` |
| `Unsupported browser 'x'` | Unknown `browser` value | Use `chrome`, `firefox` or `edge` |
| `SessionNotCreatedException` / browser not found | Browser not installed or not on the default path | Set `-Dbrowser.<name>.binary=/path/to/binary` |
| Tests pass locally but fail in CI | Headless window size or missing container flags | Keep `headless=true`, `browser.no.sandbox=true`, and rely on the configured `--window-size=1920,1080` |
| `TimeoutException` on a locator | Application changed, or genuine slowness | Inspect the failure screenshot and page source attached to the report; raise `explicit.wait.timeout.seconds` only if the application is legitimately slow |
| Allure report is empty | Report generated before tests ran | Run `mvn test` first, then `mvn allure:report` |
| `Cannot resolve allure commandline dependencies` | Requested CLI version not published on Maven Central | Keep `reportVersion` on a published version (2.35.1 is pinned for this reason) |
| `suiteXmlFiles is not supported since 3.6.0` | Surefire 3.6+ runs TestNG on the JUnit Platform | Surefire is pinned to 3.5.6; do not upgrade without migrating the suite configuration |
| JVM warning about the AspectJ agent | Weaving enabled but no `@Step` annotations found on a classpath entry | Harmless; it only affects Allure step rendering |

---

## 12. Security notes

- `test.password` carries the SauceDemo demo password as a project-level default so the suite runs
  without setup. That password is published on the application's own login page; it is not a secret
  for any other system. Override it with `TEST_PASSWORD` or `-Dtest.password` for other
  environments. No other credentials are committed.
- The optional Datadog uploader reads `DATADOG_API_KEY` from the environment and is a no-op without
  it. That key **is** a real secret and must never be added to `config.properties` or committed.
- Test data files reference credentials by token (`VALID`, `EMPTY`, `STANDARD_USER`), so real values
  never appear in CSV files, TestNG parameters or logs.
- The TestNG listener deliberately does **not** log test parameters, because data-driven rows carry
  credential references.
- Generated artefacts (`target/`, `allure-results/`, `screenshots/`, `logs/`, `.allure/`) are
  ignored by Git.
- The suite performs no destructive or load testing; it only exercises the login surface of a public
  demo application.

---

## 13. Known limitations and outstanding issues

**Limitations**

1. **Password masking is verified structurally, not visually.** The test asserts `type="password"`
   and attaches a screenshot. Programmatically proving that rendered pixels are masked would require
   OCR or image comparison, which is disproportionate for this suite.
2. **Public demo dependency.** The suite runs against a public site. Network instability or changes
   to the demo application can cause transient failures; there is no local stub.
3. **Headed mode is not exercised in the verification environment.** The container has no display
   server. The code path (`-Dheadless=false`) exists and is a one-flag change on a workstation.
4. **Cross-platform verification is partial.** Chrome was verified on Linux (container and GitHub
   Actions) and on Windows 11. Firefox and Edge were exercised on Linux only; Selenium Manager
   resolves drivers for the other platforms but that path was not executed.
5. **Locators depend on SauceDemo's `data-test` attributes.** If the application changes its markup,
   the page objects must be updated; there is no self-healing locator strategy.
6. **CSV parsing is intentionally simple** — no quoting, so fields must not contain commas. Column
   counts are validated against the header, so a malformed row fails with its file and line number.
7. **No retry mechanism**, by design. A flaky test is a defect to fix, not to mask.
8. **Allure CLI is pinned to 2.35.1** because the 2.35.6 command-line distribution is not published
   on Maven Central, even though the 2.35.6 TestNG adapter is.
9. **Chrome's sandbox needs a kernel that supports it.** Containers without user namespaces cannot
   run a sandboxed browser; set `browser.no.sandbox=true` there. The sandbox is enabled by default
   and is only disabled automatically when the JVM runs as root.

**Outstanding / next steps**

1. Add a browser matrix job (Chrome, Firefox, Edge) on a nightly schedule.
2. Add failure notifications (a Datadog monitor or a Slack webhook step) on top of the CI workflow.
3. Extend coverage to registration, password reset and session timeout once those flows are in
   scope.
4. Consider an API-based fixture for account setup if the suite grows beyond authentication.
5. Add accessibility checks (labels, ARIA attributes, keyboard-only navigation) for the login form.

---

## 14. Adding a new test

1. Add a method to the relevant page object describing the user intent (return the next page
   object).
2. Annotate it with `@Step("...")` so it appears in the Allure report.
3. Add the test method to a class extending `BaseTest`; obtain the driver with `driver()`.
4. Put scenario data in `src/test/resources/testdata` and load it through `TestDataLoader`.
5. Assert in the test, never in the page object.

---

## 15. Commands at a glance

```bash
export TEST_PASSWORD=<password>

mvn clean test                                                   # Chrome, headless, serial
mvn test -Dbrowser=firefox                                       # Firefox
mvn test -Dbrowser=edge                                          # Edge
mvn test -Dsuite.file=src/test/resources/testng-parallel.xml     # parallel
mvn allure:report                                                # build HTML report
mvn allure:serve                                                 # build and serve report
scripts/upload-test-results.sh                                   # optional Datadog upload
```

---

## 16. Continuous integration

[![CI](https://github.com/vinjavarapu/AI-Agent-QA-Evaluation/actions/workflows/ci.yml/badge.svg)](https://github.com/vinjavarapu/AI-Agent-QA-Evaluation/actions/workflows/ci.yml)

`.github/workflows/ci.yml` runs the suite on every push to `main`, every pull request, and on
demand. It uses `ubuntu-latest`, Temurin JDK 25 and the runner's preinstalled Chrome, with the Maven
repository cached between runs. A typical run takes about 40 seconds once the cache is warm.

| Step | Purpose |
| --- | --- |
| `mvn -B -ntp clean test` | Runs all 10 tests, headless Chrome |
| `mvn allure:report` | Builds the HTML report |
| Upload `allure-report` | Interactive report, 14-day retention |
| Upload `surefire-reports` | JUnit XML and text summaries |
| Upload `diagnostics` | Screenshots and logs from failing tests |
| Upload to Datadog | Test Optimization upload, skipped when unconfigured |

Reporting and upload steps use `if: always()`, so artefacts and test results are still published
when the suite fails — a failing run is the data worth looking at.

### Enabling Datadog in CI

Set the repository secret **`DATADOG_API_KEY`** (Settings → Secrets and variables → Actions). Optionally
set the repository variable **`DD_SITE`** if your organisation is not on `datadoghq.com`. Runs are
reported with `DD_ENV=ci`.

Without the secret the upload step prints `skipped: no API key` and the job still succeeds, so forks
and pull requests from contributors are never blocked by a missing credential.

