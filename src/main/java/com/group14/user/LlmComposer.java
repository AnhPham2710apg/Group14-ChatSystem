package com.group14.user;

import com.group14.user.services.ChatClient;
import com.group14.user.services.LlmClient;
import com.group14.user.transport.ClientTransport.RemoteError;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.util.Duration;

import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.prefs.Preferences;

/** Invisible attachment to the live chat input. */
public final class LlmComposer extends Region implements AutoCloseable {
    private final LlmClient client;
    private final TextField draft;
    private final Preferences settings;
    private final String defaultPrompt;
    private final PauseTransition debounce = new PauseTransition(Duration.millis(800));
    private final PauseTransition retrySuggestion = new PauseTransition(Duration.seconds(10));
    private final ChangeListener<String> draftChanged = (value, before, after) -> invalidate();
    private final EventHandler<ActionEvent> sendFilter = this::beforeSend;
    private final EventHandler<KeyEvent> tabFilter = this::applySuggestion;
    private final AutoCloseable subscription;
    private Button send;
    private Label notice;
    private long conversation, revision;
    private boolean closed, rewriting;
    private String suggestion, reviewedDraft;

    LlmComposer(LlmClient client, ChatClient chat, int actor, TextField draft, Preferences settings) {
        this.client = client;
        this.draft = draft;
        this.settings = settings;
        defaultPrompt = draft.getPromptText();
        setId("llmComposer");
        setVisible(false);
        setManaged(false);
        draft.textProperty().addListener(draftChanged);
        draft.addEventFilter(ActionEvent.ACTION, sendFilter);
        draft.addEventFilter(KeyEvent.KEY_PRESSED, tabFilter);
        sceneProperty().addListener((value, before, after) -> attach(after));
        debounce.setOnFinished(event -> suggest(true));
        retrySuggestion.setOnFinished(event -> suggest(false));
        subscription = chat.subscribe(message -> {
            if (message.conversation() == conversation && message.sender() != actor && !message.encrypted()) {
                queueSuggestion();
            }
        }, () -> {});
    }

    private void attach(Scene scene) {
        if (scene == null) invalidate();
        if (send != null) send.removeEventFilter(ActionEvent.ACTION, sendFilter);
        send = null;
        notice = null;
        if (scene == null || closed) return;
        if (scene.lookup("#sendMessage") instanceof Button button) {
            send = button;
            send.addEventFilter(ActionEvent.ACTION, sendFilter);
        }
        if (scene.lookup("#chatNotice") instanceof Label label) notice = label;
        queueSuggestion();
    }

    void conversation(long id, boolean encrypted) {
        invalidate();
        conversation = encrypted ? 0 : id;
        queueSuggestion();
    }

    private boolean available(String feature) {
        return !closed && getScene() != null && conversation > 0 && SettingsPane.enabled(settings, feature);
    }

    private void queueSuggestion() {
        if (!available(SettingsPane.SUGGEST) || !draft.getText().isEmpty()) return;
        invalidate();
        debounce.playFromStart();
    }

    private void suggest(boolean retryOnRateLimit) {
        if (!available(SettingsPane.SUGGEST) || !draft.getText().isEmpty()) return;
        long expected = revision;
        long selected = conversation;
        client.context(selected).whenCompleteAsync((rows, error) -> {
            if (error != null || stale(expected, SettingsPane.SUGGEST)) return;
            client.generate(selected, "", SettingsPane.style(settings),
                    rows.stream().map(LlmClient.Context::messageId).toList(), false)
                .whenCompleteAsync((text, failure) -> {
                    if (stale(expected, SettingsPane.SUGGEST)) return;
                    if (failure != null) {
                        Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
                        if (retryOnRateLimit && cause instanceof RemoteError remote && "RATE_LIMITED".equals(remote.code())) {
                            retrySuggestion.playFromStart();
                        }
                        return;
                    }
                    if (text.isBlank()) return;
                    suggestion = text;
                    draft.setPromptText("Gợi ý: " + text + " (Tab để dùng)");
                }, Platform::runLater);
        }, Platform::runLater);
    }

    private void applySuggestion(KeyEvent event) {
        if (event.getCode() != KeyCode.TAB || event.isShiftDown() || event.isControlDown()
                || event.isAltDown() || event.isMetaDown() || suggestion == null
                || !draft.getText().isEmpty() || !available(SettingsPane.SUGGEST)) return;
        event.consume();
        draft.setText(suggestion);
        draft.end();
    }

    private void beforeSend(ActionEvent event) {
        String original = draft.getText();
        if (!available(SettingsPane.REWRITE) || send == null || send.isDisabled()
                || original.isBlank() || original.equals(reviewedDraft)) return;
        event.consume();
        if (rewriting) return;
        rewriting = true;
        long expected = ++revision;
        if (notice != null) notice.setText("Đang sửa văn phong…");
        client.generate(conversation, original, SettingsPane.style(settings), List.of(), true)
            .whenCompleteAsync((text, error) -> {
                if (stale(expected, SettingsPane.REWRITE)) return;
                rewriting = false;
                boolean success = error == null && !text.isBlank();
                if (success) {
                    draft.setText(text);
                    draft.end();
                }
                reviewedDraft = draft.getText();
                if (notice != null) notice.setText(success
                    ? "Đã sửa văn phong. Nhấn gửi lần nữa để gửi."
                    : "AI chưa khả dụng. Nhấn gửi lần nữa để gửi bản nháp gốc.");
            }, Platform::runLater);
    }

    private boolean stale(long expected, String feature) {
        return revision != expected || !available(feature);
    }

    private void invalidate() {
        revision++;
        debounce.stop();
        retrySuggestion.stop();
        rewriting = false;
        reviewedDraft = null;
        if (suggestion != null) {
            suggestion = null;
            draft.setPromptText(defaultPrompt);
        }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        invalidate();
        attach(null);
        draft.textProperty().removeListener(draftChanged);
        draft.removeEventFilter(ActionEvent.ACTION, sendFilter);
        draft.removeEventFilter(KeyEvent.KEY_PRESSED, tabFilter);
        try { subscription.close(); } catch (Exception ignored) {}
    }
}
