package com.erp.runner;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTreeCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Two-part window (right-to-left):
 * <ul>
 *     <li>right: the ERP sidebar (module → group → screen) with a check box per screen;</li>
 *     <li>left: the Extent report of the run.</li>
 * </ul>
 * The tests run on GitHub Actions (workflow run-tests.yml); this app only starts the run,
 * follows it and downloads its report. Nothing has to be installed on the computer.
 */
public class RunnerApp extends Application {

    /** A row of the sidebar tree. */
    static final class Row {
        enum Kind { MODULE, GROUP, SCREEN }
        final Kind kind;
        final String label;
        final MenuConfig.Screen screen;
        int testCount = -1;
        String status = "";
        String statusStyle = "";

        Row(Kind kind, String label, MenuConfig.Screen screen) {
            this.kind = kind;
            this.label = label;
            this.screen = screen;
        }

        boolean runnable() { return screen != null && screen.hasTests(); }

        @Override public String toString() { return label; }
    }

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm");

    private Stage stage;
    private MenuConfig menu;
    private GitHubClient github;              // null = not signed in
    private final Map<String, Integer> testCounts = new HashMap<>();
    private final Map<String, TreeItem<Row>> itemByClass = new LinkedHashMap<>();

    private final TreeView<Row> tree = new TreeView<>();
    private final TextField search = new TextField();
    private final Label selectedLabel = new Label();
    private final Label repoLabel = new Label();
    private final Label userLabel = new Label();
    private final Button signButton = new Button();
    private final Button runButton = new Button("▶  تشغيل المحدد على GitHub");
    private final Button stopButton = new Button("■  إيقاف");
    private final Button historyButton = new Button("التشغيلات السابقة");
    private final Button openRunButton = new Button("فتح التشغيل في GitHub");
    private final Button openReportButton = new Button("فتح التقرير في المتصفح");
    private final WebView report = new WebView();
    private final TextArea log = new TextArea();
    private final TabPane tabs = new TabPane();
    private final Label statusLabel = new Label("جاهز");
    private final Label passedLabel = new Label("نجح 0");
    private final Label failedLabel = new Label("فشل 0");
    private final Label skippedLabel = new Label("تخطّى 0");
    private final Label timeLabel = new Label("");
    private final ProgressIndicator spinner = new ProgressIndicator();

    private volatile boolean running;
    private volatile Long currentRunId;
    private final AtomicBoolean stopRequested = new AtomicBoolean();
    private String currentRunUrl;
    private Path currentReport;
    private long startedAt;
    private javafx.animation.Timeline clock;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        menu = MenuConfig.loadBuiltIn();

        BorderPane root = new BorderPane();
        root.setTop(topBar());
        SplitPane split = new SplitPane(sidebarPane(), reportPane());   // RTL: first item = right side
        split.setDividerPositions(0.30);
        SplitPane.setResizableWithParent(split.getItems().get(0), false);
        root.setCenter(split);

        Scene scene = new Scene(root, 1400, 850);
        scene.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("app.css")).toExternalForm());

        stage.setTitle("مشغّل الاختبارات المؤتمتة — برايمكس");
        stage.setScene(scene);
        stage.show();

        buildTree();
        showMessage("مرحباً", "حدّد الشاشات من القائمة على اليمين ثم اضغط «تشغيل المحدد على GitHub».<br>"
                + "تعمل الاختبارات على GitHub Actions ويظهر تقريرها هنا عند انتهائها.");
        updateSignedIn(null);

        String token = AppSettings.token();
        if (token != null) signedIn(token);
    }

    // ------------------------------------------------------------------ layout

    private HBox topBar() {
        repoLabel.getStyleClass().add("path");
        updateRepoLabel();
        userLabel.getStyleClass().add("user");
        signButton.setOnAction(e -> { if (github == null) showLogin(null); else signOut(); });
        historyButton.setOnAction(e -> showHistory());
        openRunButton.setDisable(true);
        openRunButton.setOnAction(e -> { if (currentRunUrl != null) getHostServices().showDocument(currentRunUrl); });
        openReportButton.setDisable(true);
        openReportButton.setOnAction(e -> {
            if (currentReport != null && Files.exists(currentReport)) getHostServices().showDocument(currentReport.toUri().toString());
        });
        Button settings = new Button("الإعدادات");
        settings.setOnAction(e -> showSettings());

        Label title = new Label("المستودع:");
        title.getStyleClass().add("muted");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox bar = new HBox(8, title, repoLabel, grow, historyButton, openRunButton, openReportButton, settings,
                new Separator(javafx.geometry.Orientation.VERTICAL), userLabel, signButton);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("top-bar");
        return bar;
    }

    private VBox sidebarPane() {
        Label header = new Label("القائمة الجانبية");
        header.getStyleClass().add("pane-title");

        search.setPromptText("بحث عن شاشة…");
        search.textProperty().addListener((o, a, b) -> buildTree());

        tree.setShowRoot(false);
        tree.getStyleClass().add("sidebar");
        tree.setCellFactory(tv -> new SidebarCell());
        VBox.setVgrow(tree, Priority.ALWAYS);

        Button all = new Button("تحديد الكل");
        all.setOnAction(e -> setAll(true));
        Button none = new Button("إلغاء التحديد");
        none.setOnAction(e -> setAll(false));
        Button expand = new Button("توسيع");
        expand.setOnAction(e -> expandAll(tree.getRoot(), true));
        Button collapse = new Button("طي");
        collapse.setOnAction(e -> expandAll(tree.getRoot(), false));
        HBox selection = new HBox(6, all, none, expand, collapse);

        runButton.getStyleClass().add("primary");
        runButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(runButton, Priority.ALWAYS);
        runButton.setOnAction(e -> runSelected());
        stopButton.getStyleClass().add("danger");
        stopButton.setDisable(true);
        stopButton.setOnAction(e -> stopRun());
        HBox runBar = new HBox(6, runButton, stopButton);

        selectedLabel.getStyleClass().add("muted");

        VBox box = new VBox(8, header, search, tree, selection, selectedLabel, runBar);
        box.setPadding(new Insets(10));
        box.getStyleClass().add("sidebar-pane");
        box.setMinWidth(300);
        return box;
    }

    private VBox reportPane() {
        spinner.setVisible(false);
        spinner.setPrefSize(18, 18);
        passedLabel.getStyleClass().addAll("chip", "pass");
        failedLabel.getStyleClass().addAll("chip", "fail");
        skippedLabel.getStyleClass().addAll("chip", "skip");
        timeLabel.getStyleClass().add("muted");
        statusLabel.getStyleClass().add("status");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox summary = new HBox(10, spinner, statusLabel, grow, passedLabel, failedLabel, skippedLabel, timeLabel);
        summary.setAlignment(Pos.CENTER_LEFT);
        summary.getStyleClass().add("summary");

        report.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
        log.setEditable(false);
        log.getStyleClass().add("log");

        Tab reportTab = new Tab("التقرير", report);
        Tab logTab = new Tab("سجل الأحداث", log);
        reportTab.setClosable(false);
        logTab.setClosable(false);
        tabs.getTabs().addAll(reportTab, logTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        return new VBox(summary, tabs);
    }

    // ------------------------------------------------------------------ sidebar tree

    private final class SidebarCell extends CheckBoxTreeCell<Row> {
        @Override
        public void updateItem(Row row, boolean empty) {
            super.updateItem(row, empty);
            getStyleClass().removeAll("module", "group", "screen", "no-tests");
            if (empty || row == null) {
                setText(null);
                setGraphic(null);
                setDisable(false);
                setStyle("");
                return;
            }
            String text = row.label;
            if (row.kind == Row.Kind.SCREEN) {
                if (!row.runnable()) text += "   (لا توجد اختبارات)";
                else if (row.testCount >= 0) text += "   (" + row.testCount + ")";
                if (!row.status.isEmpty()) text += "   " + row.status;
            }
            setText(text);
            getStyleClass().add(row.kind.name().toLowerCase());
            if (row.kind == Row.Kind.SCREEN && !row.runnable()) getStyleClass().add("no-tests");
            setDisable(!hasRunnable(getTreeItem()) || running);
            setStyle(row.statusStyle);
        }
    }

    private static boolean hasRunnable(TreeItem<Row> item) {
        if (item == null) return false;
        if (item.getValue() != null && item.getValue().runnable()) return true;
        for (TreeItem<Row> c : item.getChildren()) if (hasRunnable(c)) return true;
        return false;
    }

    private void buildTree() {
        Set<String> checked = new HashSet<>(selectedClasses());
        Set<String> collapsed = new HashSet<>();
        if (tree.getRoot() != null) collectCollapsed(tree.getRoot(), "", collapsed);
        Map<String, Row> oldRows = new HashMap<>();
        itemByClass.forEach((k, v) -> oldRows.put(k, v.getValue()));

        String q = MenuConfig.norm(search.getText()).toLowerCase();
        CheckBoxTreeItem<Row> root = new CheckBoxTreeItem<>(new Row(Row.Kind.MODULE, "", null));
        itemByClass.clear();

        for (MenuConfig.Module m : menu.modules) {
            CheckBoxTreeItem<Row> mi = new CheckBoxTreeItem<>(new Row(Row.Kind.MODULE, m.label, null));
            for (MenuConfig.Group g : m.groups) {
                CheckBoxTreeItem<Row> parent = mi;
                CheckBoxTreeItem<Row> gi = null;
                if (g.label != null && !g.label.isBlank()) {
                    gi = new CheckBoxTreeItem<>(new Row(Row.Kind.GROUP, g.label, null));
                    parent = gi;
                }
                addScreens(parent, g.screens, q, oldRows);
                if (gi != null && (q.isEmpty() || !gi.getChildren().isEmpty())) mi.getChildren().add(gi);
            }
            if (q.isEmpty() || !mi.getChildren().isEmpty()) root.getChildren().add(mi);
        }
        expandAll(root, true);
        restoreCollapsed(root, "", collapsed);
        tree.setRoot(root);
        for (String c : checked) {
            TreeItem<Row> it = itemByClass.get(c);
            if (it instanceof CheckBoxTreeItem<Row> cb) cb.setSelected(true);
        }
        updateSelectedLabel();
    }

    /** Adds the screens of a group; a sub-group ("التحويل المخزني") becomes a group row with its own screens. */
    private void addScreens(CheckBoxTreeItem<Row> parent, List<MenuConfig.Screen> screens, String q, Map<String, Row> oldRows) {
        if (screens == null) return;
        for (MenuConfig.Screen s : screens) {
            if (s.isGroup()) {
                CheckBoxTreeItem<Row> sub = new CheckBoxTreeItem<>(new Row(Row.Kind.GROUP, s.label, null));
                addScreens(sub, s.screens, q, oldRows);
                if (q.isEmpty() || !sub.getChildren().isEmpty()) parent.getChildren().add(sub);
                continue;
            }
            if (!q.isEmpty() && !MenuConfig.norm(s.label).toLowerCase().contains(q)) continue;
            Row row = new Row(Row.Kind.SCREEN, s.label, s);
            if (s.hasTests()) {
                Row old = oldRows.get(s.testClass);
                if (old != null) { row.status = old.status; row.statusStyle = old.statusStyle; }
                row.testCount = testCounts.getOrDefault(s.testClass, -1);
            }
            CheckBoxTreeItem<Row> si = new CheckBoxTreeItem<>(row);
            parent.getChildren().add(si);
            if (s.hasTests() && !itemByClass.containsKey(s.testClass)) {
                itemByClass.put(s.testClass, si);
                si.selectedProperty().addListener((o, a, b) -> updateSelectedLabel());
            }
        }
    }

    private static void collectCollapsed(TreeItem<Row> item, String path, Set<String> out) {
        for (TreeItem<Row> c : item.getChildren()) {
            String p = path + "/" + c.getValue().label;
            if (!c.isLeaf() && !c.isExpanded()) out.add(p);
            collectCollapsed(c, p, out);
        }
    }

    private static void restoreCollapsed(TreeItem<Row> item, String path, Set<String> collapsed) {
        for (TreeItem<Row> c : item.getChildren()) {
            String p = path + "/" + c.getValue().label;
            if (collapsed.contains(p)) c.setExpanded(false);
            restoreCollapsed(c, p, collapsed);
        }
    }

    private static void expandAll(TreeItem<Row> item, boolean expanded) {
        if (item == null) return;
        item.setExpanded(expanded || item.getParent() == null);
        for (TreeItem<Row> c : item.getChildren()) expandAll(c, expanded);
    }

    private void setAll(boolean value) {
        for (TreeItem<Row> it : itemByClass.values()) ((CheckBoxTreeItem<Row>) it).setSelected(value);
        tree.refresh();
    }

    /** Checked screens that have tests, in sidebar order. */
    private List<String> selectedClasses() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, TreeItem<Row>> e : itemByClass.entrySet())
            if (((CheckBoxTreeItem<Row>) e.getValue()).isSelected()) out.add(e.getKey());
        return out;
    }

    private void updateSelectedLabel() {
        List<String> sel = selectedClasses();
        int tests = 0;
        boolean known = true;
        for (String c : sel) {
            int n = itemByClass.get(c).getValue().testCount;
            if (n < 0) known = false; else tests += n;
        }
        selectedLabel.setText("المحدد: " + sel.size() + " شاشة" + (known && !sel.isEmpty() ? " — " + tests + " حالة اختبار" : ""));
    }

    // ------------------------------------------------------------------ sign-in

    private void signedIn(String token) {
        GitHubClient client = new GitHubClient(token);
        status("التحقق من تسجيل الدخول…");
        background(() -> {
            String login = client.userLogin();
            Platform.runLater(() -> {
                github = client;
                updateSignedIn(login);
                status("جاهز");
                event("تم تسجيل الدخول باسم " + login);
            });
            loadMenuFromRepo(client);
        }, ex -> {
            if (ex instanceof GitHubClient.GitHubException g && g.status == 401) {
                AppSettings.setToken(null);
                updateSignedIn(null);
                status("انتهت صلاحية تسجيل الدخول — سجّل الدخول مرة أخرى");
            } else {
                // offline or GitHub unreachable: keep the token, try again on the next action
                github = client;
                updateSignedIn("(بدون اتصال)");
                status("تعذّر الاتصال بـ GitHub: " + ex.getMessage());
            }
        });
    }

    /** The sidebar and the @Test counts from the repository (new screens need no new exe). */
    private void loadMenuFromRepo(GitHubClient client) {
        try {
            MenuConfig fresh = MenuConfig.parse(client.fileText(AppSettings.menuPath()));
            Platform.runLater(() -> { menu = fresh; buildTree(); });
            event("تم تحميل القائمة من المستودع");
        } catch (Exception e) {
            event("استُخدمت القائمة المدمجة في التطبيق (" + e.getMessage() + ")");
        }
        List<String> classes = menu.testClasses();
        for (String c : classes) {
            try {
                int n = Results.countTests(client.fileText(Results.sourcePath(c)));
                Platform.runLater(() -> {
                    testCounts.put(c, n);
                    TreeItem<Row> it = itemByClass.get(c);
                    if (it != null) it.getValue().testCount = n;
                    tree.refresh();
                    updateSelectedLabel();
                });
            } catch (Exception ignored) {
                // count stays unknown
            }
        }
    }

    private void updateSignedIn(String login) {
        if (login == null) {
            github = null;
            userLabel.setText("غير مسجّل");
            signButton.setText("تسجيل الدخول بـ GitHub");
            if (!signButton.getStyleClass().contains("primary")) signButton.getStyleClass().add("primary");
        } else {
            userLabel.setText("👤 " + login);
            signButton.setText("تسجيل الخروج");
            signButton.getStyleClass().remove("primary");
        }
        historyButton.setDisable(login == null);
    }

    private void signOut() {
        if (running) return;
        AppSettings.setToken(null);
        updateSignedIn(null);
        event("تم تسجيل الخروج");
    }

    /** Device Flow: shows the code, opens github.com/login/device, waits for approval. */
    private void showLogin(Runnable afterSignIn) {
        Stage dlg = new Stage();
        dlg.initOwner(stage);
        dlg.initModality(Modality.WINDOW_MODAL);
        dlg.setTitle("تسجيل الدخول بـ GitHub");

        Label steps = new Label("1.  اضغط «نسخ الرمز وفتح GitHub».\n"
                + "2.  في صفحة GitHub الصق الرمز واضغط Continue، ثم Authorize.\n"
                + "3.  ارجع إلى هنا — يكتمل الدخول تلقائياً.");
        Label code = new Label("…");
        code.getStyleClass().add("device-code");
        Label state = new Label("جارٍ طلب رمز من GitHub…");
        state.getStyleClass().add("muted");
        state.setWrapText(true);
        Button open = new Button("نسخ الرمز وفتح GitHub");
        open.getStyleClass().add("primary");
        open.setDisable(true);
        Button cancel = new Button("إلغاء");
        HBox buttons = new HBox(8, open, cancel);
        VBox box = new VBox(14, steps, code, state, buttons);
        box.setPadding(new Insets(20));
        box.setAlignment(Pos.CENTER_RIGHT);
        Scene scene = new Scene(box, 520, 300);
        scene.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("app.css")).toExternalForm());
        dlg.setScene(scene);

        AtomicBoolean cancelled = new AtomicBoolean();
        cancel.setOnAction(e -> { cancelled.set(true); dlg.close(); });
        dlg.setOnHidden(e -> cancelled.set(true));

        String clientId = AppSettings.clientId();
        background(() -> {
            GitHubClient.DeviceCode dc = GitHubClient.requestDeviceCode(clientId);
            Platform.runLater(() -> {
                code.setText(dc.userCode());
                state.setText("بانتظار الموافقة في صفحة GitHub…");
                open.setDisable(false);
                open.setOnAction(e -> {
                    javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
                    cc.putString(dc.userCode());
                    javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
                    getHostServices().showDocument(dc.verificationUri());
                    state.setText("تم نسخ الرمز. بانتظار الموافقة في صفحة GitHub…");
                });
            });
            String token = GitHubClient.waitForToken(clientId, dc, cancelled::get);
            if (token == null) return;
            AppSettings.setToken(token);
            Platform.runLater(() -> {
                dlg.close();
                signedIn(token);
                if (afterSignIn != null) afterSignIn.run();
            });
        }, ex -> {
            state.setText(ex.getMessage());
            state.setStyle("-fx-text-fill: #b91c1c;");
        });
        dlg.show();
    }

    // ------------------------------------------------------------------ run on GitHub

    private void runSelected() {
        List<String> classes = selectedClasses();
        if (classes.isEmpty()) {
            alert(Alert.AlertType.INFORMATION, "اختر شاشة واحدة على الأقل من القائمة.");
            return;
        }
        if (github == null) {
            showLogin(this::runSelected);
            return;
        }

        StringBuilder spec = new StringBuilder();
        List<String> names = new ArrayList<>();
        for (String c : classes) {
            String name = itemByClass.get(c).getValue().label;
            names.add(name);
            if (spec.length() > 0) spec.append(';');
            spec.append(c).append('|').append(name.replace(";", " ").replace("|", " "));
        }
        String title = names.size() <= 3 ? String.join("، ", names)
                : String.join("، ", names.subList(0, 3)) + " (+" + (names.size() - 3) + ")";

        for (TreeItem<Row> it : itemByClass.values()) {
            Row r = it.getValue();
            r.status = classes.contains(r.screen.testClass) ? "⏳" : "";
            r.statusStyle = "";
        }
        setCounts(Map.of());
        stopRequested.set(false);
        currentRunId = null;
        currentRunUrl = null;
        openRunButton.setDisable(true);
        setRunning(true, "إرسال الطلب إلى GitHub…");
        showMessage("جارٍ التشغيل على GitHub", "الشاشات: " + escape(String.join("، ", names))
                + "<br>سيظهر التقرير هنا عند انتهاء التشغيل.");

        GitHubClient client = github;
        String requestId = GitHubClient.newRequestId();
        event("طلب تشغيل " + names.size() + " شاشة: " + String.join("، ", names));
        background(() -> {
            Long runId = client.dispatch(spec.toString(), title, requestId);
            if (runId == null) {
                status("بانتظار ظهور التشغيل على GitHub…");
                runId = client.findRun(requestId, stopRequested::get);
            }
            if (runId == null) {               // stopped before the run appeared
                Platform.runLater(() -> finishRun("أُلغي الطلب", null));
                return;
            }
            long id = runId;
            currentRunId = id;
            JsonObject run = client.run(id);
            String url = GitHubClient.str(run, "html_url");
            Platform.runLater(() -> { currentRunUrl = url; openRunButton.setDisable(false); });
            event("بدأ التشغيل على GitHub: " + url);
            if (stopRequested.get()) client.cancel(id);

            String lastShown = "";
            while (true) {
                run = client.run(id);
                String st = GitHubClient.str(run, "status");
                if ("completed".equals(st)) break;
                String text;
                if ("queued".equals(st) || "waiting".equals(st) || "pending".equals(st)) {
                    text = "في قائمة الانتظار على GitHub (قد يكون هناك تشغيل آخر يعمل الآن)";
                } else {
                    String step = client.currentStep(id);
                    text = step.isEmpty() ? "يعمل على GitHub…" : "يعمل على GitHub: " + step;
                }
                if (stopRequested.get()) text = "جارٍ الإيقاف…";
                if (!text.equals(lastShown)) { status(text); event(text); lastShown = text; }
                Thread.sleep(10_000);
            }
            String conclusion = GitHubClient.str(run, "conclusion");
            status("انتهى التشغيل — تحميل التقرير…");
            Path dir = downloadReport(client, id);
            String end = switch (conclusion) {
                case "success" -> "انتهى — كل الاختبارات نجحت";
                case "failure" -> "انتهى — توجد اختبارات فاشلة";
                case "cancelled" -> "أُوقف التشغيل";
                case "timed_out" -> "انتهى الوقت المسموح للتشغيل";
                default -> "انتهى (" + conclusion + ")";
            };
            Platform.runLater(() -> finishRun(end, dir));
        }, ex -> {
            event("✗ " + ex.getMessage());
            finishRun("خطأ: " + ex.getMessage(), null);
            if (ex instanceof GitHubClient.GitHubException g && g.status == 401) {
                AppSettings.setToken(null);
                updateSignedIn(null);
            }
        });
    }

    /** Downloads the "test-report" artifact into %LOCALAPPDATA%\PrimexTestRunner\runs\<id> (cached). */
    private Path downloadReport(GitHubClient client, long runId) throws Exception {
        Path dir = AppSettings.dataDir().resolve("runs").resolve(Long.toString(runId));
        if (Results.findReport(dir).isPresent()) return dir;
        for (int i = 0; i < 4; i++) {                  // the artifact can appear a few seconds late
            if (client.downloadArtifact(runId, "test-report", dir)) return dir;
            Thread.sleep(5000);
        }
        event("لا يوجد تقرير مرفق بهذا التشغيل");
        return null;
    }

    private void stopRun() {
        if (!running) return;
        stopRequested.set(true);
        status("جارٍ الإيقاف…");
        Long id = currentRunId;
        GitHubClient client = github;
        if (id != null && client != null) {
            background(() -> { client.cancel(id); event("طُلب إيقاف التشغيل على GitHub"); },
                    ex -> event("تعذّر الإيقاف: " + ex.getMessage()));
        }
    }

    private void finishRun(String message, Path dir) {
        setRunning(false, message);
        showRunResult(dir);
        for (TreeItem<Row> it : itemByClass.values()) {
            Row r = it.getValue();
            if (r.status.equals("⏳")) r.status = "";
        }
        tree.refresh();
        event(message);
    }

    /** Report + statuses next to the screens, from an unzipped artifact. */
    private void showRunResult(Path dir) {
        if (dir == null) return;
        Map<String, Results.Count> counts = Results.fromXml(Results.findXml(dir).orElse(null));
        for (TreeItem<Row> it : itemByClass.values()) {
            Row r = it.getValue();
            Results.Count c = counts.get(r.screen.testClass);
            if (c == null || c.total() == 0) { r.status = ""; r.statusStyle = ""; continue; }
            StringBuilder s = new StringBuilder();
            if (c.passed > 0) s.append("✓").append(c.passed).append("  ");
            if (c.failed > 0) s.append("✗").append(c.failed).append("  ");
            if (c.skipped > 0) s.append("⤼").append(c.skipped);
            r.status = s.toString().trim();
            r.statusStyle = c.failed > 0 ? "-fx-text-fill: #c62828;"
                    : (c.passed == 0 ? "-fx-text-fill: #9a6700;" : "-fx-text-fill: #1b7f3b;");
        }
        setCounts(counts);
        tree.refresh();
        Optional<Path> html = Results.findReport(dir);
        if (html.isPresent()) {
            currentReport = html.get();
            openReportButton.setDisable(false);
            report.getEngine().load(currentReport.toUri() + "?t=" + System.currentTimeMillis());
            tabs.getSelectionModel().select(0);
        } else {
            showMessage("لا يوجد تقرير", "لم يُرفق تقرير بهذا التشغيل. افتح التشغيل في GitHub لمعرفة السبب.");
        }
    }

    private void setCounts(Map<String, Results.Count> counts) {
        int p = 0, f = 0, s = 0;
        for (Results.Count c : counts.values()) { p += c.passed; f += c.failed; s += c.skipped; }
        passedLabel.setText("نجح " + p);
        failedLabel.setText("فشل " + f);
        skippedLabel.setText("تخطّى " + s);
    }

    private void setRunning(boolean value, String text) {
        running = value;
        statusLabel.setText(text);
        spinner.setVisible(value);
        runButton.setDisable(value);
        stopButton.setDisable(!value);
        historyButton.setDisable(value || github == null);
        signButton.setDisable(value);
        if (value) {
            startedAt = System.currentTimeMillis();
            timeLabel.setText("00:00");
            clock = new javafx.animation.Timeline(new javafx.animation.KeyFrame(Duration.seconds(1), e -> {
                long sec = (System.currentTimeMillis() - startedAt) / 1000;
                timeLabel.setText(sec >= 3600 ? String.format("%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60)
                        : String.format("%02d:%02d", sec / 60, sec % 60));
            }));
            clock.setCycleCount(javafx.animation.Animation.INDEFINITE);
            clock.play();
        } else if (clock != null) {
            clock.stop();
        }
        tree.refresh();
    }

    // ------------------------------------------------------------------ previous runs

    private void showHistory() {
        if (github == null) return;
        GitHubClient client = github;
        status("تحميل قائمة التشغيلات…");
        background(() -> {
            JsonArray runs = client.recentRuns(30);
            Platform.runLater(() -> {
                status("جاهز");
                pickRun(runs);
            });
        }, ex -> status("تعذّر تحميل التشغيلات: " + ex.getMessage()));
    }

    private void pickRun(JsonArray runs) {
        List<JsonObject> list = new ArrayList<>();
        for (JsonElement e : runs) list.add(e.getAsJsonObject());
        ListView<JsonObject> view = new ListView<>();
        view.getItems().addAll(list);
        view.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(JsonObject r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) { setText(null); return; }
                String icon = switch (GitHubClient.str(r, "conclusion")) {
                    case "success" -> "✓";
                    case "failure" -> "✗";
                    case "cancelled" -> "■";
                    case "" -> "⏳";
                    default -> "•";
                };
                String when = "";
                try {
                    when = OffsetDateTime.parse(GitHubClient.str(r, "created_at"))
                            .atZoneSameInstant(ZoneId.systemDefault()).format(WHEN);
                } catch (Exception ignored) { }
                String actor = r.has("actor") ? GitHubClient.str(r.getAsJsonObject("actor"), "login") : "";
                String title = GitHubClient.str(r, "display_title").replaceAll("\\s*\\[[^\\]]*]$", "");
                setText(icon + "   #" + GitHubClient.str(r, "run_number") + "   " + when + "   " + actor + "\n      " + title);
            }
        });
        Dialog<JsonObject> d = new Dialog<>();
        d.initOwner(stage);
        d.setTitle("التشغيلات السابقة");
        d.setHeaderText("اختر تشغيلاً لعرض تقريره");
        d.getDialogPane().setContent(view);
        d.getDialogPane().setPrefSize(640, 480);
        d.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        ButtonType show = new ButtonType("عرض التقرير", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(show, ButtonType.CANCEL);
        d.setResultConverter(b -> b == show ? view.getSelectionModel().getSelectedItem() : null);
        view.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && view.getSelectionModel().getSelectedItem() != null) {
            d.setResult(view.getSelectionModel().getSelectedItem()); d.close(); } });
        d.showAndWait().ifPresent(this::openPastRun);
    }

    private void openPastRun(JsonObject run) {
        long id = run.get("id").getAsLong();
        if (!"completed".equals(GitHubClient.str(run, "status"))) {
            alert(Alert.AlertType.INFORMATION, "هذا التشغيل لم ينتهِ بعد.");
            return;
        }
        currentRunUrl = GitHubClient.str(run, "html_url");
        openRunButton.setDisable(false);
        GitHubClient client = github;
        status("تحميل تقرير التشغيل #" + GitHubClient.str(run, "run_number") + "…");
        spinner.setVisible(true);
        background(() -> {
            Path dir = downloadReport(client, id);
            Platform.runLater(() -> {
                spinner.setVisible(false);
                status("تقرير التشغيل #" + GitHubClient.str(run, "run_number"));
                timeLabel.setText("");
                if (dir == null) showMessage("لا يوجد تقرير", "هذا التشغيل ليس له تقرير مرفق (أو انتهت مدة حفظه على GitHub).");
                else showRunResult(dir);
            });
        }, ex -> { spinner.setVisible(false); status("تعذّر تحميل التقرير: " + ex.getMessage()); });
    }

    // ------------------------------------------------------------------ settings

    private void showSettings() {
        TextField clientId = new TextField(AppSettings.clientId());
        TextField owner = new TextField(AppSettings.owner());
        TextField repo = new TextField(AppSettings.repo());
        TextField branch = new TextField(AppSettings.branch());
        TextField workflow = new TextField(AppSettings.workflow());
        clientId.setPromptText("Ov23…");
        for (TextField f : List.of(clientId, owner, repo, branch, workflow)) {
            f.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
            f.setPrefColumnCount(28);
        }
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.addRow(0, new Label("Client ID (OAuth App):"), clientId);
        g.addRow(1, new Label("صاحب المستودع:"), owner);
        g.addRow(2, new Label("المستودع:"), repo);
        g.addRow(3, new Label("الفرع:"), branch);
        g.addRow(4, new Label("ملف الـ workflow:"), workflow);

        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(stage);
        d.setTitle("الإعدادات");
        d.setHeaderText("تُحفظ على هذا الجهاز فقط.");
        d.getDialogPane().setContent(g);
        d.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (d.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        boolean repoChanged = !owner.getText().trim().equals(AppSettings.owner())
                || !repo.getText().trim().equals(AppSettings.repo());
        AppSettings.set("github.clientId", clientId.getText());
        AppSettings.set("github.owner", owner.getText());
        AppSettings.set("github.repo", repo.getText());
        AppSettings.set("github.branch", branch.getText());
        AppSettings.set("github.workflow", workflow.getText());
        updateRepoLabel();
        String token = AppSettings.token();
        if (token != null && !running) {
            if (repoChanged) testCounts.clear();
            signedIn(token);                // new client with the new repository, reload the menu
        }
    }

    private void updateRepoLabel() {
        repoLabel.setText(AppSettings.owner() + "/" + AppSettings.repo() + "  (" + AppSettings.branch() + ")");
    }

    // ------------------------------------------------------------------ helpers

    interface Work { void run() throws Exception; }

    /** Runs {@code work} off the UI thread; {@code onError} runs on the UI thread. */
    private void background(Work work, java.util.function.Consumer<Exception> onError) {
        Thread t = new Thread(() -> {
            try {
                work.run();
            } catch (Exception ex) {
                Platform.runLater(() -> onError.accept(ex));
            }
        }, "github");
        t.setDaemon(true);
        t.start();
    }

    private void status(String text) {
        if (Platform.isFxApplicationThread()) statusLabel.setText(text);
        else Platform.runLater(() -> statusLabel.setText(text));
    }

    private void event(String text) {
        String line = java.time.LocalTime.now().withNano(0) + "   " + text + "\n";
        if (Platform.isFxApplicationThread()) log.appendText(line);
        else Platform.runLater(() -> log.appendText(line));
    }

    private void showMessage(String title, String html) {
        report.getEngine().loadContent("<html><body style='font-family:Segoe UI,Tahoma;direction:rtl;"
                + "color:#555;display:flex;align-items:center;justify-content:center;height:90vh;margin:0'>"
                + "<div style='text-align:center;max-width:600px;line-height:1.8'><h2 style='color:#1f2937'>"
                + escape(title) + "</h2><p>" + html + "</p></div></body></html>");
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void alert(Alert.AlertType type, String text) {
        Alert a = new Alert(type, text, ButtonType.OK);
        a.initOwner(stage);
        a.setHeaderText(null);
        a.getDialogPane().setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        a.showAndWait();
    }
}
