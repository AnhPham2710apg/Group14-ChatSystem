package com.group14.user;

import com.group14.user.services.LlmClient;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;

/** Composer attachment. The chat owner supplies a real conversation ID and encryption state. */
public final class LlmComposer extends VBox implements AutoCloseable {
    private final LlmClient client;
    private final TextInputControl draft;
    private final Button rewrite=new Button("Sửa văn phong"),suggest=new Button("Gợi ý trả lời"),cancel=new Button("Hủy AI"),use=new Button("Dùng gợi ý");
    private final ComboBox<String> style=new ComboBox<>();
    private final Label status=new Label("Chọn hội thoại đã kết nối để dùng AI.");
    private final TextArea result=new TextArea();
    private final ToggleButton toggle=new ToggleButton();
    private final VBox details=new VBox(6);
    private final Tooltip toggleHint=new Tooltip();
    private long conversation,revision;
    private boolean encrypted,closed,busy;
    private Alert confirmation;
    public LlmComposer(LlmClient client,TextInputControl draft){
        super(6);this.client=client;this.draft=draft;setId("llmComposer");
        com.group14.common.ui.ChoiceLabels.apply(style);style.getItems().setAll("NEUTRAL","FRIENDLY","FORMAL");style.setValue("NEUTRAL");
        result.setEditable(false);result.setWrapText(true);result.setPrefRowCount(2);result.setVisible(false);result.setManaged(false);
        // Same card language as the Settings page: heading, muted notice, labelled control, then actions.
        var heading=new Label("Trợ lý AI");heading.getStyleClass().add("application-context");
        var voiceLabel=new Label("Giọng văn");voiceLabel.getStyleClass().add("muted");
        var voice=new HBox(8,voiceLabel,style);voice.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        var gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        var top=new HBox(12,heading,gap,voice);top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        status.getStyleClass().add("muted");status.setWrapText(true);
        rewrite.getStyleClass().add("primary");use.getStyleClass().add("primary");
        var actions=new FlowPane(8,8,rewrite,suggest,cancel);
        var useRow=new HBox(use);useRow.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        useRow.visibleProperty().bind(result.visibleProperty());useRow.managedProperty().bind(result.managedProperty());
        result.getStyleClass().add("ai-result");
        details.getStyleClass().add("ai-panel");details.setId("llmDetails");details.getChildren().setAll(top,status,actions,result,useRow);
        VBox.setMargin(details,new javafx.geometry.Insets(0,18,10,18));
        details.visibleProperty().bind(toggle.selectedProperty());details.managedProperty().bind(toggle.selectedProperty());
        var icon=new javafx.scene.shape.SVGPath();icon.setContent("M12 3 L14.4 9.6 L21 12 L14.4 14.4 L12 21 L9.6 14.4 L3 12 L9.6 9.6 Z");icon.getStyleClass().add("ai-toggle-icon");
        toggle.setGraphic(icon);toggle.setId("llmToggle");toggle.setTooltip(toggleHint);toggle.getStyleClass().add("ai-toggle");
        var bar=new HBox(toggle);bar.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);bar.getStyleClass().add("ai-toggle-bar");
        getStyleClass().add("llm-composer");getChildren().setAll(bar,details);
        toggle.selectedProperty().addListener((o,before,expanded)->{if(!expanded)invalidate();updateButtons();});
        rewrite.setOnAction(e->start(true));suggest.setOnAction(e->start(false));
        cancel.setOnAction(e->{invalidate();status.setText("Đã hủy. Bản nháp được giữ nguyên.");});
        use.setOnAction(e->{String selected=result.getText();invalidate();draft.setText(selected);});
        draft.textProperty().addListener((o,a,b)->invalidate());updateButtons();
    }
    public void conversation(long id,boolean encrypted){
        boolean changed=this.conversation!=id||this.encrypted!=encrypted;
        invalidate();this.conversation=id;this.encrypted=encrypted;if(changed)toggle.setSelected(false);
        status.setText(idleText());updateButtons();
    }
    private void start(boolean rewriting){
        if(closed || busy || !toggle.isSelected() || conversation<=0 || encrypted)return;
        long expected=++revision;String original=draft.getText();long selected=conversation;
        busy=true;updateButtons();status.setText("Đang chuẩn bị nội dung…");
        var context=rewriting?java.util.concurrent.CompletableFuture.<List<LlmClient.Context>>completedFuture(List.of()):client.context(selected);
        context.whenCompleteAsync((rows,error)->{
            if(stale(expected))return;
            if(error!=null){failed();return;}
            String preview=(rewriting?"Bản nháp:\n"+original:"Các đoạn tin nhắn:\n"+rows.stream().map(LlmClient.Context::text).collect(java.util.stream.Collectors.joining("\n"))+"\nBản nháp:\n"+original);
            var alert=new Alert(Alert.AlertType.CONFIRMATION,"Gửi nội dung dưới đây tới nhà cung cấp AI?",ButtonType.CANCEL,ButtonType.OK);
            alert.getDialogPane().setId("llmConsent");
            var text=new TextArea(preview);text.setEditable(false);text.setWrapText(true);alert.getDialogPane().setContent(new VBox(8,new Label("Nội dung sẽ được chia sẻ với dịch vụ AI"),text));
            if(getScene()!=null)alert.initOwner(getScene().getWindow());
            confirmation=alert;
            String selectedStyle=style.getValue();
            alert.setOnHidden(event->{
              if(confirmation==alert)confirmation=null;
              if(stale(expected))return;
              if(alert.getResult()!=ButtonType.OK){invalidate();status.setText("Đã hủy. Bản nháp được giữ nguyên.");return;}
              status.setText("Đang chờ AI…");
              client.generate(selected,original,selectedStyle,rows.stream().map(LlmClient.Context::messageId).toList(),rewriting)
                .whenCompleteAsync((value,failure)->{
                    if(stale(expected))return;
                    busy=false;updateButtons();
                    if(failure!=null){failed();return;}
                    result.setText(value);result.setVisible(true);result.setManaged(true);use.setDisable(false);
                    status.setText("Xem lại gợi ý. Tin nhắn chưa được gửi.");
                },Platform::runLater);
            });
            // No nested application event loop; view/session invalidation can dismiss the dialog.
            com.group14.common.ui.AppDialogs.prepare(alert,getScene()==null?null:getScene().getWindow());alert.show();
        },Platform::runLater);
    }
    private String idleText(){return closed?"Công cụ AI đã đóng.":encrypted?"AI không khả dụng trong hội thoại mã hóa.":conversation>0?"AI chỉ chia sẻ nội dung sau khi bạn xác nhận.":"Chọn hội thoại đã kết nối để dùng AI.";}
    private boolean stale(long expected){return closed || revision!=expected;}
    private void failed(){busy=false;updateButtons();status.setText("AI chưa khả dụng hoặc quyền đã thay đổi. Bản nháp được giữ nguyên.");}
    private void invalidate(){revision++;busy=false;if(confirmation!=null){var previous=confirmation;confirmation=null;previous.close();}result.clear();result.setVisible(false);result.setManaged(false);use.setDisable(true);updateButtons();status.setText(idleText());}
    private void updateButtons(){boolean unavailable=closed || conversation<=0 || encrypted;toggle.setDisable(unavailable);
        String hint=closed?"Công cụ AI đã đóng.":encrypted?"AI không khả dụng trong hội thoại mã hóa.":conversation<=0?"Chọn một hội thoại để dùng AI.":toggle.isSelected()?"Đóng công cụ AI":"Mở công cụ AI";toggleHint.setText(hint);toggle.setAccessibleText(hint);rewrite.setDisable(unavailable || busy || draft.getText().isBlank());suggest.setDisable(unavailable || busy);cancel.setDisable(!busy);use.setDisable(true);}
    @Override public void close(){closed=true;toggle.setSelected(false);invalidate();}
}
