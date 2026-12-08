package com.group14.user;

import com.group14.common.ui.AppDialogs;
import com.group14.common.ui.ChoiceLabels;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.prefs.Preferences;

/** AI choices belong to the signed-in account on this device. */
final class SettingsPane extends VBox {
    static final String SUGGEST = "suggest";
    static final String REWRITE = "rewrite";
    private static final String ENABLED = "enabled";
    private static final String DISABLED = "disabled";
    private static final List<String> STYLES = List.of("NEUTRAL", "FRIENDLY", "FORMAL");
    private static final String DATA_NOTICE = "Chỉ áp dụng cho hội thoại không mã hóa. Tùy tính năng, nội dung bản nháp hoặc tối đa 10 tin nhắn gần nhất được gửi tới nhà cung cấp AI.";

    SettingsPane(Preferences settings) {
        setId("userSettings");
        getStyleClass().add("application-page");
        getStylesheets().add(getClass().getResource("/com/group14/common/styles/application.css").toExternalForm());
        var title = new Label("Cài đặt");
        title.getStyleClass().add("application-page-title");
        var heading = new Label("Trợ lý AI");
        heading.getStyleClass().add("application-context");
        var explanation = new Label(DATA_NOTICE);
        explanation.setWrapText(true);
        explanation.getStyleClass().add("muted");
        var suggest = toggle(settings, SUGGEST, "llmSuggest", "Gợi ý trả lời tự động",
            "Tối đa 10 tin nhắn gần nhất trong hội thoại đang mở sẽ được gửi tới nhà cung cấp AI để tạo gợi ý.");
        var rewrite = toggle(settings, REWRITE, "llmRewrite", "Sửa văn phong trước khi gửi",
            "Bản nháp sẽ được gửi tới nhà cung cấp AI khi bạn nhấn gửi để sửa văn phong.");
        var voice = new ComboBox<String>();
        voice.setId("llmStyle");
        ChoiceLabels.apply(voice);
        voice.getItems().setAll(STYLES);
        voice.setValue(style(settings));
        voice.setOnAction(event -> settings.put("style", voice.getValue()));
        var voiceLabel = new Label("Giọng văn");
        voiceLabel.setLabelFor(voice);
        var panel = new VBox(16, heading, explanation, suggest, rewrite, new VBox(6, voiceLabel, voice));
        panel.getStyleClass().add("ai-settings-panel");
        getChildren().addAll(title, panel);
    }

    static boolean enabled(Preferences settings, String feature) {
        return ENABLED.equals(settings.get(feature, null));
    }

    static String style(Preferences settings) {
        String saved = settings.get("style", STYLES.getFirst());
        return STYLES.contains(saved) ? saved : STYLES.getFirst();
    }

    private CheckBox toggle(Preferences settings, String feature, String id, String title, String sharing) {
        var toggle = new CheckBox(title);
        toggle.setId(id);
        toggle.setSelected(enabled(settings, feature));
        toggle.setOnAction(event -> {
            if (settings.get(feature, null) == null) {
                var dialog = new Alert(Alert.AlertType.CONFIRMATION, sharing, ButtonType.CANCEL, ButtonType.OK);
                dialog.setTitle(title);
                dialog.setHeaderText("Cho phép chia sẻ nội dung với nhà cung cấp AI?");
                dialog.getDialogPane().setId("llmConsent");
                AppDialogs.prepare(dialog, getScene().getWindow());
                dialog.setOnHidden(hidden -> {
                    if (dialog.getResult() == ButtonType.OK && getScene() != null) settings.put(feature, ENABLED);
                    else toggle.setSelected(false);
                });
                dialog.show();
            } else {
                settings.put(feature, toggle.isSelected() ? ENABLED : DISABLED);
            }
        });
        return toggle;
    }
}
