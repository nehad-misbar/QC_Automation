package com.erp.runner;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** The few GitHub calls the app needs: Device Flow sign-in, run a workflow, follow it, get its report. */
public class GitHubClient {

    private static final String API = "https://api.github.com";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .followRedirects(HttpClient.Redirect.NEVER)   // artifact download: redirect handled by hand (no token to the storage host)
            .build();

    /** An error with a message the user can read (Arabic). */
    public static class GitHubException extends IOException {
        private static final long serialVersionUID = 1L;
        public final int status;
        public GitHubException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    // ------------------------------------------------------------------ Device Flow sign-in

    public record DeviceCode(String deviceCode, String userCode, String verificationUri, int interval, int expiresIn) {}

    public static DeviceCode requestDeviceCode(String clientId) throws IOException, InterruptedException {
        if (clientId == null || clientId.isBlank()) {
            throw new GitHubException(0, "لم يُضبط Client ID الخاص بـ OAuth App بعد. أدخله من «الإعدادات».");
        }
        JsonObject o = postForm("https://github.com/login/device/code",
                Map.of("client_id", clientId, "scope", "public_repo"));
        if (o.has("error")) {
            throw new GitHubException(0, deviceError(o));
        }
        if (!o.has("device_code") || !o.has("user_code")) {
            throw new GitHubException(0, "رد غير متوقع من GitHub عند طلب الرمز: " + o);
        }
        return new DeviceCode(o.get("device_code").getAsString(), o.get("user_code").getAsString(),
                o.has("verification_uri") ? o.get("verification_uri").getAsString() : "https://github.com/login/device",
                o.has("interval") ? o.get("interval").getAsInt() : 5,
                o.has("expires_in") ? o.get("expires_in").getAsInt() : 900);
    }

    /** Waits until the user approves in the browser; returns the access token, or null when cancelled. */
    public static String waitForToken(String clientId, DeviceCode code, BooleanSupplier cancelled)
            throws IOException, InterruptedException {
        long interval = Math.max(5, code.interval());
        long deadline = System.currentTimeMillis() + code.expiresIn() * 1000L;
        while (System.currentTimeMillis() < deadline) {
            for (int i = 0; i < interval * 10; i++) {
                if (cancelled.getAsBoolean()) return null;
                Thread.sleep(100);
            }
            JsonObject o = postForm("https://github.com/login/oauth/access_token", Map.of(
                    "client_id", clientId,
                    "device_code", code.deviceCode(),
                    "grant_type", "urn:ietf:params:oauth:grant-type:device_code"));
            if (o.has("access_token")) return o.get("access_token").getAsString();
            String error = o.has("error") ? o.get("error").getAsString() : "";
            switch (error) {
                case "authorization_pending" -> { }
                case "slow_down" -> interval = o.has("interval") ? o.get("interval").getAsLong() : interval + 5;
                default -> throw new GitHubException(0, deviceError(o));
            }
        }
        throw new GitHubException(0, "انتهت صلاحية الرمز قبل الموافقة. حاول مرة أخرى.");
    }

    private static String deviceError(JsonObject o) {
        String e = o.has("error") ? o.get("error").getAsString() : "";
        return switch (e) {
            case "expired_token" -> "انتهت صلاحية الرمز قبل الموافقة. حاول مرة أخرى.";
            case "access_denied" -> "تم رفض الطلب في صفحة GitHub.";
            case "incorrect_client_credentials" -> "Client ID غير صحيح. راجعه في «الإعدادات».";
            case "device_flow_disabled" -> "خيار Enable Device Flow غير مفعّل في إعدادات OAuth App على GitHub.";
            default -> "خطأ من GitHub: " + e + (o.has("error_description") ? " — " + o.get("error_description").getAsString() : "");
        };
    }

    private static JsonObject postForm(String url, Map<String, String> form) throws IOException, InterruptedException {
        String body = form.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        try {
            return JsonParser.parseString(res.body()).getAsJsonObject();
        } catch (RuntimeException notJson) {
            throw new GitHubException(res.statusCode(), "رد غير متوقع من GitHub (" + res.statusCode() + ")");
        }
    }

    // ------------------------------------------------------------------ API with the token

    private final String token;
    private final String owner;
    private final String repo;

    public GitHubClient(String token) {
        this.token = token;
        this.owner = AppSettings.owner();
        this.repo = AppSettings.repo();
    }

    public String repoUrl() {
        return "https://github.com/" + owner + "/" + repo;
    }

    private String repoApi() {
        return API + "/repos/" + owner + "/" + repo;
    }

    private HttpRequest.Builder request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28");
    }

    private HttpResponse<String> send(HttpRequest req) throws IOException, InterruptedException {
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() >= 400) throw error(res.statusCode(), res.body());
        return res;
    }

    private static GitHubException error(int status, String body) {
        String msg = "";
        try { msg = JsonParser.parseString(body).getAsJsonObject().get("message").getAsString(); } catch (Exception ignored) { }
        String text = switch (status) {
            case 401 -> "انتهت صلاحية تسجيل الدخول. سجّل الدخول بـ GitHub مرة أخرى.";
            case 403 -> msg.toLowerCase().contains("rate limit")
                    ? "تم تجاوز حد طلبات GitHub مؤقتاً، حاول بعد قليل."
                    : "حسابك لا يملك صلاحية تشغيل الاختبارات على المستودع. اطلب من صاحب المستودع إضافتك كمشارك (Collaborator).";
            case 404 -> "لم يتم العثور على المستودع أو ملف الـ workflow (" + AppSettings.workflow()
                    + ") في الفرع " + AppSettings.branch() + "، أو حسابك ليس مشاركاً في المستودع.";
            case 422 -> "رفض GitHub الطلب: " + msg;
            default -> "خطأ من GitHub (" + status + "): " + msg;
        };
        return new GitHubException(status, text);
    }

    private JsonObject getJson(String url) throws IOException, InterruptedException {
        return JsonParser.parseString(send(request(url).GET().build()).body()).getAsJsonObject();
    }

    /** Login name of the signed-in user. */
    public String userLogin() throws IOException, InterruptedException {
        return getJson(API + "/user").get("login").getAsString();
    }

    /** Text of a file of the repository (branch of the settings). */
    public String fileText(String path) throws IOException, InterruptedException {
        String url = repoApi() + "/contents/" + path.replace(" ", "%20")
                + "?ref=" + URLEncoder.encode(AppSettings.branch(), StandardCharsets.UTF_8);
        return send(request(url).header("Accept", "application/vnd.github.raw+json").GET().build()).body();
    }

    /**
     * Starts the tests workflow.
     *
     * @return the run id when GitHub returns it, otherwise null (find it with {@link #findRun}).
     */
    public Long dispatch(String classes, String title, String requestId) throws IOException, InterruptedException {
        JsonObject inputs = new JsonObject();
        inputs.addProperty("classes", classes);
        inputs.addProperty("title", title.length() > 200 ? title.substring(0, 200) : title);
        inputs.addProperty("request_id", requestId);
        JsonObject body = new JsonObject();
        body.addProperty("ref", AppSettings.branch());
        body.add("inputs", inputs);
        HttpResponse<String> res = send(request(repoApi() + "/actions/workflows/" + AppSettings.workflow() + "/dispatches")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build());
        try {
            JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
            if (o.has("workflow_run_id")) return o.get("workflow_run_id").getAsLong();
        } catch (Exception noBody) {
            // 204 No Content
        }
        return null;
    }

    /** The run started by {@link #dispatch}: its title holds the request id (run-name of the workflow). */
    public Long findRun(String requestId, BooleanSupplier cancelled) throws IOException, InterruptedException {
        for (int i = 0; i < 40 && !cancelled.getAsBoolean(); i++) {
            for (JsonElement e : recentRuns(20)) {
                JsonObject run = e.getAsJsonObject();
                if (run.has("display_title") && run.get("display_title").getAsString().contains(requestId)) {
                    return run.get("id").getAsLong();
                }
            }
            Thread.sleep(3000);
        }
        if (cancelled.getAsBoolean()) return null;
        throw new GitHubException(0, "بدأ الطلب لكن لم يظهر التشغيل على GitHub خلال دقيقتين. افتح صفحة Actions للتحقق.");
    }

    public JsonArray recentRuns(int count) throws IOException, InterruptedException {
        return getJson(repoApi() + "/actions/workflows/" + AppSettings.workflow() + "/runs?per_page=" + count)
                .getAsJsonArray("workflow_runs");
    }

    public JsonObject run(long runId) throws IOException, InterruptedException {
        return getJson(repoApi() + "/actions/runs/" + runId);
    }

    /** Name of the step that is running now, or "" (for the status line). */
    public String currentStep(long runId) throws IOException, InterruptedException {
        JsonArray jobs = getJson(repoApi() + "/actions/runs/" + runId + "/jobs").getAsJsonArray("jobs");
        for (JsonElement j : jobs) {
            JsonArray steps = j.getAsJsonObject().getAsJsonArray("steps");
            if (steps == null) continue;
            for (JsonElement s : steps) {
                JsonObject step = s.getAsJsonObject();
                if ("in_progress".equals(str(step, "status"))) return str(step, "name");
            }
        }
        return "";
    }

    public void cancel(long runId) throws IOException, InterruptedException {
        send(request(repoApi() + "/actions/runs/" + runId + "/cancel")
                .POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    /**
     * Downloads the run's artifact {@code name} and unzips it into {@code dir}.
     *
     * @return false when the run has no such artifact (yet).
     */
    public boolean downloadArtifact(long runId, String name, Path dir) throws IOException, InterruptedException {
        JsonArray artifacts = getJson(repoApi() + "/actions/runs/" + runId + "/artifacts").getAsJsonArray("artifacts");
        String url = null;
        for (JsonElement e : artifacts) {
            JsonObject a = e.getAsJsonObject();
            if (name.equals(str(a, "name")) && !a.get("expired").getAsBoolean()) url = str(a, "archive_download_url");
        }
        if (url == null) return false;

        HttpResponse<InputStream> res = HTTP.send(request(url).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
        if (res.statusCode() == 302 || res.statusCode() == 301) {
            String location = res.headers().firstValue("location").orElseThrow();
            res.body().close();
            res = HTTP.send(HttpRequest.newBuilder(URI.create(location)).timeout(Duration.ofMinutes(5)).GET().build(),
                    HttpResponse.BodyHandlers.ofInputStream());
        }
        if (res.statusCode() >= 400) {
            String body = new String(res.body().readAllBytes(), StandardCharsets.UTF_8);
            throw error(res.statusCode(), body);
        }
        Files.createDirectories(dir);
        Path root = dir.toAbsolutePath().normalize();
        try (ZipInputStream zip = new ZipInputStream(res.body())) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path out = root.resolve(entry.getName()).normalize();
                if (!out.startsWith(root)) continue;              // no "../" paths
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    Files.copy(zip, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return true;
    }

    static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    /** Request ids: short, unique enough, safe in a run title. */
    public static String newRequestId() {
        return Long.toString(System.currentTimeMillis(), 36) + Integer.toString((int) (Math.random() * 1296), 36);
    }
}
