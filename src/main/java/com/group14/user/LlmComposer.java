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
    private long conversation,revision;
    private boolean encrypted,closed,busy;
    private Alert confirmation;
    public LlmComposer(LlmClient client,TextInputControl draft){
        super(6);this.client=client;this.draft=draft;setId("llmComposer");
        com.group14.common.ui.ChoiceLabels.apply(style);style.getItems().setAll("NEUTRAL","FRIENDLY","FORMAL");style.setValue("NEUTRAL");
        result.setEditable(false);result.setWrapText(true);result.setPrefRowCount(2);result.setVisible(false);result.setManaged(false);
        var tools=new FlowPane(8,6,style,rewrite,suggest,cancel,use);getStyleClass().add("live-ai-tools");getChildren().setAll(tools,status,result);
        rewrite.setOnAction(e->start(true));suggest.setOnAction(e->start(false));
        cancel.setOnAction(e->{invalidate();status.setText("Đã hủy. Bản nháp được giữ nguyên.");});
        use.setOnAction(e->{String selected=result.getText();invalidate();draft.setText(selected);});
        draft.textProperty().addListener((o,a,b)->invalidate());updateButtons();
    }
    public void conversation(long id,boolean encrypted){
        invalidate();this.conversation=id;this.encrypted=encrypted;
        status.setText(encrypted?"AI không khả dụng trong hội thoại mã hóa.":id>0?"AI chỉ chia sẻ nội dung sau khi bạn xác nhận.":"Chọn hội thoại đã kết nối để dùng AI.");updateButtons();
    }
    private void start(boolean rewriting){
        if(closed || busy || conversation<=0 || encrypted)return;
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
    private boolean stale(long expected){return closed || revision!=expected;}
    private void failed(){busy=false;updateButtons();status.setText("AI chưa khả dụng hoặc quyền đã thay đổi. Bản nháp được giữ nguyên.");}
    private void invalidate(){revision++;busy=false;if(confirmation!=null){var previous=confirmation;confirmation=null;previous.close();}result.clear();result.setVisible(false);result.setManaged(false);use.setDisable(true);updateButtons();}
    private void updateButtons(){boolean unavailable=closed || conversation<=0 || encrypted;rewrite.setDisable(unavailable || busy || draft.getText().isBlank());suggest.setDisable(unavailable || busy);cancel.setDisable(!busy);use.setDisable(true);}
    @Override public void close(){closed=true;invalidate();}
}
