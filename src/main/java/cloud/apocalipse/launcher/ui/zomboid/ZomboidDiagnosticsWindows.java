package cloud.apocalipse.launcher.ui.zomboid;

import cloud.apocalipse.launcher.games.zomboid.ZomboidDiagnostics;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

final class ZomboidDiagnosticsWindows {
    private ZomboidDiagnosticsWindows() {}

    static Stage openLog(Stage owner, Path path, ResourceBundle messages) {
        TextArea text = new TextArea();
        text.getStyleClass().add("details-log");
        text.setEditable(false);
        text.setWrapText(true);
        text.setStyle("-fx-font-family: monospace;");
        text.setPromptText(messages.getString("diagnostics.logWaiting"));

        Stage window = window(owner, messages.getString("status.console"), text, 850, 530);
        poll(window, Duration.millis(400), () -> ZomboidDiagnostics.logTail(path), new Consumer<String>() {
            private String displayedTail;

            @Override
            public void accept(String tail) {
                // TextArea filters carriage returns and other control characters from the displayed text.
                if (!tail.equals(displayedTail)) {
                    text.setText(tail);
                    text.positionCaret(text.getLength());
                    text.setScrollTop(Double.MAX_VALUE);
                    displayedTail = tail;
                }
                text.setPromptText(messages.getString("diagnostics.logWaiting"));
            }
        }, failure -> text.setPromptText(messages.getString(failure instanceof NoSuchFileException
                ? "diagnostics.logWaiting" : "diagnostics.readFailed")));
        return window;
    }

    static Stage openTelemetry(Stage owner, Path path, ResourceBundle messages) {
        String title = messages.getString("diagnostics.telemetryTitle");
        Label heading = new Label(title);
        heading.getStyleClass().add("section-title");
        Label statistics = new Label(messages.getString("diagnostics.telemetryWaiting"));
        statistics.setWrapText(true);
        VBox content = new VBox(14, heading, statistics);
        content.setPadding(new Insets(20));
        content.getStyleClass().add("glass-panel");

        Stage window = window(owner, title, content, 460, 260);
        poll(window, Duration.seconds(1), () -> ZomboidDiagnostics.frameSummary(path), result ->
                statistics.setText(result.map(summary -> formatSummary(summary, messages))
                        .orElseGet(() -> messages.getString("diagnostics.telemetryNoFrames"))),
                failure -> statistics.setText(messages.getString(failure instanceof NoSuchFileException
                        ? "diagnostics.telemetryWaiting" : "diagnostics.readFailed")));
        return window;
    }

    private static String formatSummary(ZomboidDiagnostics.FrameSummary summary, ResourceBundle messages) {
        String rate = summary.cadenceSamples() == 0 ? "—"
                : String.format(messages.getLocale(), "%.1f", summary.averageFrameStepRate());
        return String.format(messages.getLocale(), messages.getString("diagnostics.telemetryStats"),
                summary.frames(), rate, summary.meanFrameMillis(), summary.maxFrameMillis(), summary.slowFrames());
    }

    private static Stage window(Stage owner, String title, Parent content, int width, int height) {
        Stage window = new Stage();
        window.initOwner(owner);
        window.setTitle(title);
        Scene scene = new Scene(content, width, height);
        scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        window.setScene(scene);
        return window;
    }

    private static <T> void poll(Stage window, Duration period, Callable<T> read,
                                 Consumer<T> onRead, Consumer<Throwable> onFailure) {
        ScheduledService<T> poller = new ScheduledService<>() {
            @Override protected Task<T> createTask() {
                return new Task<>() {
                    @Override protected T call() throws Exception { return read.call(); }
                };
            }
        };
        poller.setPeriod(period);
        poller.setBackoffStrategy(null);
        poller.setOnSucceeded(event -> onRead.accept(poller.getValue()));
        poller.setOnFailed(event -> onFailure.accept(poller.getException()));
        window.setOnHidden(event -> poller.cancel());
        window.show();
        poller.start();
    }
}
