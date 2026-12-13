package com.erp.automation.base;

import com.erp.automation.config.ConfigReader;
import com.erp.automation.core.DriverFactory;
import com.erp.automation.core.DriverManager;
import com.erp.automation.pages.LoginPage;
import com.erp.automation.pages.components.DocumentForm;
import com.erp.automation.pages.inventory.InventoryPage;
import com.erp.automation.ui.ApiRecorder;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriverException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;

import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Base class for every screen under Inventory → Operations (المخزون → العمليات).
 *
 * <p>Same responsibilities as {@link SalesBaseTest}, for the Inventory module:</p>
 * <ul>
 *     <li>log in and open المخزون → العمليات before every test;</li>
 *     <li>let the subclass open its own screen through {@link #openScreen(InventoryPage)};</li>
 *     <li>the shared helpers: bounded retries, explicit waits and actions judged by the
 *     server's answer (toast + recorded API calls).</li>
 * </ul>
 *
 * <p>The helpers are the same as in {@link SalesBaseTest} (kept here so the Purchasing and
 * Sales suites are not touched). Once the three modules are stable they can move into one
 * shared module base class.</p>
 */
public abstract class InventoryBaseTest extends BaseTest {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    /** Upper bound for "retry until it works" loops so a test can never hang forever. */
    protected static final int DEFAULT_MAX_ATTEMPTS = 5;

    /** Polling interval of the explicit waits below (not a fixed wait for the UI). */
    protected static final long POLL_MILLIS = 200;

    // =========================
    // Setup
    // =========================

    /**
     * Runs after {@link BaseTest#setUp()}, so {@code driver} is ready here. One retry in a
     * fresh browser when Chrome stops answering during login (same as Sales / Purchasing).
     */
    @BeforeMethod(alwaysRun = true)
    public void loginAndOpenScreen() {
        try {
            loginAndOpenScreenOnce();
        } catch (WebDriverException firstTry) {
            log.warn("Login / opening the screen failed ({}). Retrying once in a new browser.",
                    firstTry.getClass().getSimpleName() + ": " + firstLine(firstTry.getMessage()));
            restartBrowser();
            try {
                loginAndOpenScreenOnce();
            } catch (WebDriverException secondTry) {
                secondTry.addSuppressed(firstTry);
                throw secondTry;
            }
        }
    }

    private void loginAndOpenScreenOnce() {
        new LoginPage(driver)
                .open(ConfigReader.get("baseUrl"))
                .login(ConfigReader.get("username"), ConfigReader.get("password"));

        InventoryPage inventoryPage = new InventoryPage(driver);
        inventoryPage.clickInventory();
        inventoryPage.clickOperations();
        openScreen(inventoryPage);
    }

    private void restartBrowser() {
        try {
            DriverManager.quitDriver();
        } catch (RuntimeException alreadyGone) {
            log.warn("Closing the hung browser failed: {}", firstLine(alreadyGone.getMessage()));
        }
        driver = DriverFactory.createDriver(ConfigReader.get("browser"));
        DriverManager.setDriver(driver);
        driver.manage().window().maximize();
    }

    private static String firstLine(String text) {
        return text == null ? "" : text.lines().findFirst().orElse("");
    }

    /** Opens the screen under test from المخزون → العمليات and initialises its page object. */
    protected abstract void openScreen(InventoryPage inventoryPage);

    // =========================
    // Retry and waits
    // =========================

    /** Repeats {@code attempt} until it returns true, at most {@code maxAttempts} times, then fails. */
    protected void retryUntilSuccessful(String description, int maxAttempts, BooleanSupplier attempt) {
        for (int i = 1; i <= maxAttempts; i++) {
            if (attempt.getAsBoolean()) {
                return;
            }
            log.warn("{} failed (attempt {}/{}). Current URL: {}", description, i, maxAttempts, driver.getCurrentUrl());
        }
        Assert.fail(description + " did not succeed after " + maxAttempts + " attempts.");
    }

    /** Repeats {@code condition} until it is true or {@code timeout} passes, then fails with {@code what}. */
    protected void waitUntil(String what, Duration timeout, BooleanSupplier condition) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                if (condition.getAsBoolean()) {
                    return;
                }
            } catch (StaleElementReferenceException | NoSuchElementException rerendered) {
                // the page re-rendered; check again
            }
            pause(POLL_MILLIS);
        }
        Assert.fail("Timed out after " + timeout.toSeconds() + " s waiting for " + what + ". URL: " + driver.getCurrentUrl());
    }

    /** True when {@code condition} becomes true within {@code timeout} (no failure). */
    protected boolean becomesTrue(Duration timeout, BooleanSupplier condition) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                if (condition.getAsBoolean()) {
                    return true;
                }
            } catch (StaleElementReferenceException | NoSuchElementException rerendered) {
                // check again
            }
            pause(POLL_MILLIS);
        }
        return false;
    }

    /** Re-reads {@code reader} until it returns {@code expected} (max 10 s); returns the last value read. */
    protected String waitUntilEquals(Supplier<String> reader, String expected) {
        long end = System.currentTimeMillis() + 10_000;
        String value = "";
        while (System.currentTimeMillis() < end) {
            try {
                value = reader.get();
                if (expected.equals(value)) {
                    return value;
                }
            } catch (StaleElementReferenceException | NoSuchElementException ignored) {
                // form re-rendering; read again
            }
            pause(POLL_MILLIS);
        }
        return value;
    }

    /** Waits (max 5 s) for a confirmation dialog of {@code form}; true when one is open. */
    protected boolean waitForConfirmDialog(DocumentForm form) {
        return becomesTrue(Duration.ofSeconds(5), form::isDialogOpen);
    }

    // =========================
    // Actions judged by the server's answer
    // =========================

    /** What the screen (toast) and the server (recorded API calls) answered to an action. */
    protected record ActionOutcome(DocumentForm.Toast toast, List<String> apiCalls) {

        /** True when the toast or an API answer contains {@code text} (spaces normalised). */
        public boolean mentions(String text) {
            String wanted = text.replaceAll("\\s+", " ");
            return (toast != null && toast.fullText().replaceAll("\\s+", " ").contains(wanted))
                    || apiCalls.stream().anyMatch(c -> c.replaceAll("\\s+", " ").contains(wanted));
        }

        /** True when the toast is an error or an API call of the action answered 4xx / 5xx. */
        public boolean isRejected(String apiPart) {
            String part = apiPart.toLowerCase();
            return (toast != null && toast.isError())
                    || apiCalls.stream().anyMatch(c -> c.toLowerCase().contains(part) && c.matches("(?s).* -> [45]\\d\\d .*"));
        }

        @Override
        public String toString() {
            return "toast=" + (toast == null ? "none" : toast.fullText().replace('\n', ' ')) + ", api=" + apiCalls;
        }
    }

    /**
     * Runs {@code action} while recording the API calls, then returns the toast of {@code form}
     * (null when none appears) and the calls once one contains {@code apiPart} (max 10 s).
     */
    protected ActionOutcome performAndRecord(DocumentForm form, String apiPart, Runnable action) {
        ApiRecorder recorder = new ApiRecorder(driver);
        recorder.startRecordingApiCalls();
        action.run();
        DocumentForm.Toast toast = null;
        try {
            toast = form.waitForToast();
        } catch (TimeoutException noToast) {
            // judged by the API call
        }
        long end = System.currentTimeMillis() + 10_000;
        List<String> calls = recorder.getRecordedApiCalls();
        String part = apiPart.toLowerCase();
        while (calls.stream().noneMatch(c -> c.toLowerCase().contains(part)) && System.currentTimeMillis() < end) {
            pause(POLL_MILLIS);
            calls = recorder.getRecordedApiCalls();
        }
        ActionOutcome outcome = new ActionOutcome(toast, calls);
        log.info("Outcome of {}: {}", apiPart, outcome);
        return outcome;
    }

    /** The {@code apiPart} request was sent and answered 2xx, with no error toast. */
    protected void assertAccepted(String what, String apiPart, ActionOutcome outcome) {
        String part = apiPart.toLowerCase();
        boolean sent = outcome.apiCalls().stream().anyMatch(c -> c.toLowerCase().contains(part));
        boolean ok = outcome.apiCalls().stream()
                .anyMatch(c -> c.toLowerCase().contains(part) && c.matches("(?s).* -> 2\\d\\d .*"));
        Assert.assertTrue(sent, what + ": no " + apiPart + " request was sent. " + outcome);
        Assert.assertTrue(ok && (outcome.toast() == null || !outcome.toast().isError()), what + " was rejected: " + outcome);
    }

    // =========================
    // Fixed pause (polling only)
    // =========================

    /** Polling pause used by the explicit waits above; never as a fixed wait for the UI. */
    protected void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Test thread was interrupted.", e);
        }
    }
}
