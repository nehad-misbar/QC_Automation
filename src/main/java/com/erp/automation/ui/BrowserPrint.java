package com.erp.automation.ui;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Replaces the browser's {@code print()} with a recorder, so "طباعة" in a print preview never opens
 * Chrome's own print dialog.
 *
 * <p>Why (mvn runs, 2026-12-03): the preview's "طباعة" calls {@code window.print()}. Chrome's
 * dialog blocks the page, so Selenium's click on that button never returned and the run hung; the
 * {@code java.awt.Robot} that pressed Enter only worked when Chrome had the keyboard focus, which it
 * does not in a Maven run. Checked in QC on 2026-12-03 (إشعارات اوامر الاستلام, view/92): with the
 * recorder the click returns at once, {@code print()} is recorded once on the main window, no dialog
 * opens and nothing is sent to a printer.</p>
 *
 * <p>Call {@link #intercept(WebDriver)} right before the click, then {@link #waitForPrintRequest}.</p>
 */
public final class BrowserPrint {

    private BrowserPrint() {
    }

    /**
     * Installs the recorder on the page and on every frame (also frames made later, through the
     * {@code contentWindow} getter). Safe to call more than once; a page reload removes it.
     */
    public static void intercept(WebDriver driver) {
        ((JavascriptExecutor) driver).executeScript(
                "window.__printRequests = [];"
                        + "const stub = (w, where) => {"
                        + "  if (!w || w.__printStubbed) return;"
                        + "  try {"
                        + "    w.print = function () {"
                        + "      let text = '';"
                        + "      try { text = (w.document.body && w.document.body.innerText || '').trim(); } catch (e) { text = ''; }"
                        + "      window.__printRequests.push({where: where, length: text.length});"
                        + "    };"
                        + "    w.__printStubbed = true;"
                        + "  } catch (e) { }"
                        + "};"
                        + "stub(window, 'page');"
                        + "document.querySelectorAll('iframe').forEach((f, i) => stub(f.contentWindow, 'frame ' + i));"
                        + "if (!window.__contentWindowPatched) {"
                        + "  const own = Object.getOwnPropertyDescriptor(HTMLIFrameElement.prototype, 'contentWindow');"
                        + "  Object.defineProperty(HTMLIFrameElement.prototype, 'contentWindow', {configurable: true,"
                        + "    get() { const w = own.get.call(this); stub(w, 'frame'); return w; }});"
                        + "  window.__contentWindowPatched = true;"
                        + "}");
    }

    /**
     * Waits until the page asked to print (after {@link #intercept}); returns the recorded requests.
     *
     * @throws AssertionError when no print was requested within {@code timeout}
     */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> waitForPrintRequest(WebDriver driver, Duration timeout) {
        try {
            return new WebDriverWait(driver, timeout).until(d -> {
                Object requests = ((JavascriptExecutor) d).executeScript("return window.__printRequests || [];");
                List<Map<String, Object>> list = (List<Map<String, Object>>) requests;
                return list.isEmpty() ? null : list;
            });
        } catch (org.openqa.selenium.TimeoutException none) {
            throw new AssertionError("\"طباعة\" did not ask the browser to print within " + timeout.toSeconds() + " s.");
        }
    }
}
