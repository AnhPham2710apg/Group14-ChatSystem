package com.group14.user;

import com.group14.user.services.ChatClient;
import com.group14.user.services.ChatClient.*;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

/** DIRECT workspace. All I/O lives in typed adapters; callbacks are scoped to this view/selection. */
public final class LiveDirectPane extends BorderPane implements AutoCloseable {
    public record Pending(long conversation,UUID nonce,String content) {}
    public record Drafts(Map<Long,String> text,List<Pending> pending) {
        public Drafts{text=Map.copyOf(text);pending=List.copyOf(pending);}
        public static Drafts empty(){return new Drafts(Map.of(),List.of());}
    }
    private final ChatClient client;
    private final int actor;
    private final BiConsumer<Long,Boolean> selected;
    private final ListView<Conversation> conversations=new ListView<>();
    private final ListView<Message> messages=new ListView<>();
    private final ListView<Hit> results=new ListView<>();
    private final TextField draft=new TextField(),query=new TextField();
    private final Label title=new Label("Chọn một cuộc trò chuyện"),notice=new Label("Mở Bạn bè để bắt đầu trò chuyện.");
    private final Button send=new Button("Gửi"),retry=new Button("Thử gửi lại"),older=new Button("Tin cũ hơn"),more=new Button("Thêm hội thoại"),searchMore=new Button("Thêm kết quả");
    private final Map<Long,String> drafts=new HashMap<>();
    private final Map<Long,Pending> pending=new HashMap<>();
    private final TreeMap<Long,Message> rows=new TreeMap<>();
    private final Map<Long,Integer> peers=new HashMap<>();
    private com.group14.user.services.SpamClient spam;
    private final Button report=new Button("Báo cáo spam");
    private AutoCloseable subscription,groupSubscription;
    private com.group14.user.services.GroupClient groups;
    private final Map<Long,Integer> groupIds=new HashMap<>();
    private boolean groupSelected,canSend=true,encrypted;
    private long permissionRevision;
    private Dialog<?> confirmation;
    private long conversation,selectionRevision,listRevision,historyRevision,searchRevision,openRevision;
    private String listCursor,historyCursor,searchCursor,searchQuery;
    private Long searchConversation;
    private boolean closed,visible=true,sending,updatingList,reporting;
    public LiveDirectPane(ChatClient client,int actor,BiConsumer<Long,Boolean> selected,Drafts saved){
        this.client=client;this.actor=actor;this.selected=selected;drafts.putAll(saved.text());saved.pending().forEach(p->pending.put(p.conversation(),p));
        setId("liveDirectChat");setPadding(new Insets(12));
        conversations.setId("liveConversations");messages.setId("liveMessages");draft.setId("messageInput");query.setId("chatSearch");notice.setId("chatNotice");send.setId("sendMessage");retry.setId("retryMessage");
        title.getStyleClass().add("section-heading");draft.setPromptText("Nhập tin nhắn…");query.setPromptText("Tìm trong cuộc trò chuyện");
        var refresh=new Button("Tải lại");refresh.setOnAction(e->{refreshConversations(false);if(conversation>0)loadHistory(false);});
        var side=new VBox(10,new Label("Tin nhắn"),refresh,conversations,more);side.setPrefWidth(245);VBox.setVgrow(conversations,Priority.ALWAYS);setLeft(side);BorderPane.setMargin(side,new Insets(0,12,0,0));
        more.setOnAction(e->refreshConversations(true));older.setOnAction(e->loadHistory(true));
        var find=new Button("Tìm");var all=new CheckBox("Mọi hội thoại");find.setOnAction(e->search(all.isSelected(),false));query.setOnAction(e->find.fire());searchMore.setOnAction(e->search(all.isSelected(),true));
        var hide=new Button("Ẩn tin đã chọn");hide.setOnAction(e->{var m=messages.getSelectionModel().getSelectedItem();if(m!=null)mutate(client.hide(conversation,m.id()),"Đã ẩn tin ở phía bạn.");});
        var clear=new Button("Xóa lịch sử phía tôi");clear.setOnAction(e->confirmClear());
        results.setId("chatSearchResults");results.setPrefHeight(125);results.setVisible(false);results.setManaged(false);searchMore.setVisible(false);searchMore.setManaged(false);
        results.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null)around(b);});
        var tools=new HBox(8,query,find,all);HBox.setHgrow(query,Priority.ALWAYS);
        var discard=new Button("Bỏ lần gửi");discard.setOnAction(e->{if(sending||!pending.containsKey(conversation))return;confirm("Tin có thể đã tới máy chủ. Bỏ lần gửi đang chờ và tải lại trước khi soạn tin mới?",()->{pending.remove(conversation);loadHistory(false);updateButtons();});});
        var compose=new HBox(8,draft,send,retry,discard);HBox.setHgrow(draft,Priority.ALWAYS);
        report.setId("reportSpam");report.setOnAction(e->reportSpam());
        var body=new VBox(10,title,tools,results,searchMore,older,messages,new HBox(8,hide,clear,report),compose,notice);VBox.setVgrow(messages,Priority.ALWAYS);setCenter(body);
        messages.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Message m,boolean empty){super.updateItem(m,empty);setGraphic(null);setText(null);if(!empty&&m!=null){var label=new Label((m.sender()==actor?"Bạn": "Người gửi #"+m.sender())+"\n"+(m.encrypted()?"Tin mã hóa chưa được hỗ trợ ở màn DIRECT này.":m.content()));label.setWrapText(true);label.maxWidthProperty().bind(v.widthProperty().subtract(45));setGraphic(label);}}});
        conversations.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(!updatingList&&b!=null)choose(b.id(),b.title(),b.type());});
        draft.textProperty().addListener((o,a,b)->updateButtons());send.setOnAction(e->send());draft.setOnAction(e->send());retry.setOnAction(e->retry());
        subscription=client.subscribe(m->{if(closed)return;refreshConversations(false);if(m.conversation()==conversation){loadHistory(false);}else if(m.sender()!=actor){client.ack(m.conversation(),m.id(),false).exceptionally(e->null);}},d->{if(!closed&&d.conversation()==conversation&&d.user()!=actor)notice.setText(d.read()>0?"Người nhận đã đọc đến tin #"+d.read():"Đã giao đến tin #"+d.delivered());});
        draft.setText(drafts.getOrDefault(0L,""));refreshConversations(false);updateButtons();
    }
    public void connectGroups(com.group14.user.services.GroupClient groups){this.groups=groups;groupSubscription=client.subscribeGroups(group->{if(closed)return;refreshConversations(false);if(groupSelected&&Objects.equals(groupIds.get(conversation),group))refreshGroupPermission();});}
    public TextField input(){return draft;}
    public void connectSpam(com.group14.user.services.SpamClient spam){this.spam=spam;updateButtons();}
    public long conversation(){return conversation;}
    public Drafts snapshot(){saveDraft();return new Drafts(drafts,new ArrayList<>(pending.values()));}
    public void activate(boolean active){visible=active;if(!active){dismiss();openRevision++;searchRevision++;selected.accept(0L,false);}else{if(groupSelected)refreshGroupPermission();else selected.accept(conversation,false);if(conversation>0)loadHistory(false);}}
    public void open(int userId,String name){
        long expected=++openRevision;notice.setText("Đang mở cuộc trò chuyện…");
        client.openDirect(userId).whenCompleteAsync((id,error)->{if(closed||!visible||expected!=openRevision)return;if(error!=null){failed(error);return;}peers.put(id,userId);choose(id,name,"DIRECT");refreshConversations(false);},Platform::runLater);
    }
    private void saveDraft(){drafts.put(conversation,draft.getText());}
    private void choose(long id,String name,String type){
        if(!"DIRECT".equals(type)&&(!"GROUP".equals(type)||groups==null||!groupIds.containsKey(id))){
            dismiss();saveDraft();selectionRevision++;historyRevision++;searchRevision++;openRevision++;conversation=0;sending=false;reporting=false;canSend=false;groupSelected=false;
            rows.clear();messages.getItems().clear();draft.clear();title.setText(name);selected.accept(0L,false);
            notice.setText("Chat nhóm sẽ khả dụng sau khi hoàn tất tích hợp nhóm.");updateButtons();return;
        }
        if(id==conversation)return;
        dismiss();saveDraft();selectionRevision++;historyRevision++;searchRevision++;openRevision++;conversation=id;sending=false;reporting=false;groupSelected="GROUP".equals(type);canSend=!groupSelected;encrypted=false;rows.clear();messages.getItems().clear();historyCursor=null;
        results.getItems().clear();results.setVisible(false);results.setManaged(false);searchMore.setVisible(false);searchMore.setManaged(false);
        title.setText(name);draft.setText(drafts.getOrDefault(id,""));notice.setText(pending.containsKey(id)?"Có tin chưa xác nhận. Dùng Thử gửi lại để giữ nguyên mã gửi.":"Đang tải lịch sử…");
        selected.accept(visible&&!groupSelected?id:0L,false);updateButtons();if(groupSelected)refreshGroupPermission();else loadHistory(false);
    }
    private void refreshConversations(boolean append){
        if(closed || append&&listCursor==null)return;long expected=++listRevision;
        client.conversations(append?listCursor:null).whenCompleteAsync((page,error)->{
            if(closed||expected!=listRevision)return;if(error!=null){failed(error);return;}
            var values=new LinkedHashMap<Long,Conversation>();if(append)conversations.getItems().forEach(c->values.put(c.id(),c));page.items().forEach(c->values.put(c.id(),c));
            page.items().forEach(c->{if(c.peerUserId()!=null)peers.put(c.id(),c.peerUserId());if(c.groupId()!=null)groupIds.put(c.id(),c.groupId());});
            updatingList=true;
            try{conversations.getItems().setAll(values.values());conversations.getSelectionModel().clearSelection();values.values().stream().filter(c->c.id()==conversation).findFirst().ifPresent(c->conversations.getSelectionModel().select(c));}
            finally{updatingList=false;}
            listCursor=page.cursor();more.setDisable(listCursor==null);updateButtons();
        },Platform::runLater);
    }
    private void refreshGroupPermission(){
        if(closed||!groupSelected||groups==null)return;long id=conversation,view=selectionRevision,request=++permissionRevision;Integer group=groupIds.get(id);if(group==null)return;
        canSend=false;selected.accept(0L,false);updateButtons();
        groups.group(group).whenCompleteAsync((detail,error)->{
            if(stale(id,view)||request!=permissionRevision)return;
            if(error!=null){canSend=false;historyRevision++;searchRevision++;rows.clear();messages.getItems().clear();results.getItems().clear();dismiss();notice.setText("Quyền nhóm đã thay đổi. Chọn lại nhóm sau khi kiểm tra quyền.");selected.accept(0L,false);updateButtons();return;}
            encrypted=detail.group().encrypted();canSend=!encrypted&&detail.group().closedAt()==null&&detail.members().stream().anyMatch(m->m.userId()==actor&&m.active());
            selected.accept(visible&&canSend?id:0L,encrypted);updateButtons();if(encrypted){historyRevision++;rows.clear();messages.getItems().clear();notice.setText("Nhóm mã hóa cần chức năng khóa chưa được tích hợp; không gửi plaintext.");}else{loadHistory(false);if(!canSend)notice.setText("Nhóm đã đóng hoặc không còn quyền gửi.");}
        },Platform::runLater);
    }
    private void loadHistory(boolean append){
        if(closed||conversation<=0||encrypted||append&&historyCursor==null)return;
        long id=conversation,view=selectionRevision,request=++historyRevision;
        client.history(id,append?historyCursor:null).whenCompleteAsync((page,error)->{
            if(stale(id,view)||request!=historyRevision)return;if(error!=null){failed(error);return;}
            if(!append)rows.clear();page.items().forEach(m->rows.put(m.id(),m));messages.getItems().setAll(rows.values());historyCursor=page.cursor();older.setDisable(historyCursor==null);
            notice.setText(pending.containsKey(id)?"Có tin chưa xác nhận. Bạn có thể thử gửi lại.":rows.isEmpty()?"Chưa có tin nhắn. Gửi tin đầu tiên để bắt đầu.":"Đã tải lịch sử.");
            if(!rows.isEmpty()){long latest=rows.lastKey();client.ack(id,latest,false).exceptionally(e->null);if(visible&&getScene()!=null&&getScene().getWindow()!=null&&getScene().getWindow().isFocused())client.ack(id,latest,true).exceptionally(e->null);if(!append)messages.scrollTo(messages.getItems().size()-1);}
        },Platform::runLater);
    }
    private boolean stale(long id,long view){return closed||id!=conversation||view!=selectionRevision;}
    private void send(){
        if(closed||!canSend||conversation<=0||sending||draft.getText().isBlank()||pending.containsKey(conversation))return;
        var item=new Pending(conversation,UUID.randomUUID(),draft.getText());pending.put(conversation,item);transmit(item);
    }
    private void retry(){var item=pending.get(conversation);if(item!=null&&!sending&&canSend)transmit(item);}
    private void transmit(Pending item){
        long view=selectionRevision;sending=true;updateButtons();notice.setText("Đang gửi…");
        client.send(item.conversation(),item.nonce(),item.content()).whenCompleteAsync((message,error)->{
            if(closed)return;
            if(error==null){pending.remove(item.conversation(),item);if(Objects.equals(drafts.get(item.conversation()),item.content()))drafts.remove(item.conversation());}
            if(stale(item.conversation(),view))return;sending=false;
            if(error!=null){failed(error);notice.setText(notice.getText()+" Tin được giữ để thử lại.");}
            else{if(draft.getText().equals(item.content()))draft.clear();loadHistory(false);refreshConversations(false);}
            updateButtons();
        },Platform::runLater);
    }
    private void updateButtons(){send.setDisable(closed||!canSend||conversation<=0||sending||draft.getText().isBlank()||pending.containsKey(conversation));retry.setDisable(closed||!canSend||sending||!pending.containsKey(conversation));report.setDisable(closed||groupSelected||reporting||spam==null||conversation<=0||!peers.containsKey(conversation));}
    private record Report(String reason,String detail){}
    private void reportSpam(){
        Integer peer=peers.get(conversation);if(closed||groupSelected||reporting||spam==null||peer==null||conversation<=0)return;
        dismiss();long id=conversation,view=selectionRevision;var dialog=new Dialog<Report>();dialog.setTitle("Báo cáo spam");dialog.initOwner(getScene().getWindow());dialog.getDialogPane().setId("spamReportDialog");
        var reason=new ComboBox<String>();reason.getItems().setAll("SPAM","HARASSMENT","SCAM","OTHER");reason.setValue("SPAM");reason.setId("spamReason");
        reason.setConverter(new javafx.util.StringConverter<>(){public String toString(String v){return v==null?"":switch(v){case "SPAM"->"Tin rác";case "HARASSMENT"->"Quấy rối";case "SCAM"->"Lừa đảo";default->"Khác";};}public String fromString(String v){throw new UnsupportedOperationException();}});
        var detail=new TextArea();detail.setPromptText("Mô tả tối đa 500 ký tự");detail.setPrefRowCount(3);detail.setId("spamDetail");var validation=new Label();validation.setWrapText(true);
        dialog.getDialogPane().setContent(new VBox(8,new Label("Báo cáo người đang trò chuyện"),reason,detail,validation));var submit=new ButtonType("Gửi báo cáo",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().setAll(submit,ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(submit).addEventFilter(javafx.event.ActionEvent.ACTION,e->{if(detail.getText().codePointCount(0,detail.getText().length())>500||"OTHER".equals(reason.getValue())&&detail.getText().isBlank()){validation.setText("Vui lòng nhập mô tả hợp lệ, tối đa 500 ký tự.");e.consume();}});
        dialog.setResultConverter(b->b==submit?new Report(reason.getValue(),detail.getText()):null);confirmation=dialog;
        dialog.setOnHidden(e->{if(confirmation!=dialog)return;confirmation=null;var value=dialog.getResult();if(value==null||stale(id,view))return;reporting=true;updateButtons();spam.report(peer,value.reason(),value.detail()).whenCompleteAsync((reportId,error)->{if(stale(id,view))return;reporting=false;updateButtons();if(error!=null)failed(error);else notice.setText("Đã gửi báo cáo #"+reportId+". Quản trị viên sẽ xem xét.");},Platform::runLater);});dialog.show();
    }
    private void mutate(CompletableFuture<Void> action,String success){long id=conversation,view=selectionRevision;action.whenCompleteAsync((v,e)->{if(stale(id,view))return;if(e!=null){failed(e);return;}notice.setText(success);loadHistory(false);refreshConversations(false);},Platform::runLater);}
    private void confirmClear(){
        if(rows.isEmpty())return;long id=conversation,view=selectionRevision,through=rows.lastKey();
        confirm("Chỉ xóa lịch sử phía bạn đến tin đang hiển thị. Tiếp tục?",()->{if(!stale(id,view))mutate(client.clear(id,through),"Đã xóa lịch sử phía bạn.");});
    }
    private void confirm(String text,Runnable action){dismiss();long id=conversation,view=selectionRevision;var dialog=new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.CANCEL,ButtonType.OK);dialog.initOwner(getScene().getWindow());confirmation=dialog;dialog.setOnHidden(e->{if(confirmation!=dialog)return;confirmation=null;if(!stale(id,view)&&dialog.getResult()==ButtonType.OK)action.run();});dialog.show();}
    private void dismiss(){if(confirmation!=null){var old=confirmation;confirmation=null;old.close();}}
    private void search(boolean all,boolean append){
        if(query.getText().isBlank()||!all&&conversation<=0)return;
        if(append&&searchCursor==null)return;
        if(!append){searchQuery=query.getText();searchConversation=all?null:conversation;}
        long expected=++searchRevision;
        client.search(searchQuery,searchConversation,append?searchCursor:null).whenCompleteAsync((page,error)->{
            if(closed||expected!=searchRevision||!visible)return;if(error!=null){failed(error);return;}
            if(!append)results.getItems().clear();results.getItems().addAll(page.items());results.setVisible(true);results.setManaged(true);searchCursor=page.cursor();searchMore.setVisible(searchCursor!=null);searchMore.setManaged(searchCursor!=null);
            notice.setText(results.getItems().isEmpty()?"Không tìm thấy tin nhắn.":"Chọn kết quả để mở đoạn tin.");
        },Platform::runLater);
    }
    private void around(Hit hit){
        if(hit.conversation()!=conversation){
            var target=conversations.getItems().stream().filter(c->c.id()==hit.conversation()).findFirst().orElse(null);
            if(target==null){notice.setText("Tải hội thoại từ danh sách trước khi mở kết quả này.");return;}
            choose(target.id(),target.title(),target.type());if(conversation!=hit.conversation())return;
        }
        long id=conversation,view=selectionRevision,request=++historyRevision;
        client.around(id,hit.message()).whenCompleteAsync((items,error)->{if(stale(id,view)||request!=historyRevision)return;if(error!=null){failed(error);return;}rows.clear();items.forEach(m->rows.put(m.id(),m));messages.getItems().setAll(rows.values());historyCursor=rows.isEmpty()?null:Long.toString(rows.firstKey());older.setDisable(historyCursor==null);for(var m:items)if(m.id()==hit.message()){messages.getSelectionModel().select(m);messages.scrollTo(m);break;}},Platform::runLater);
    }
    private void failed(Throwable error){while(error.getCause()!=null)error=error.getCause();notice.setText(error.getMessage()==null?"Không thể kết nối. Vui lòng đăng nhập lại.":error.getMessage());}
    @Override public void close(){if(closed)return;dismiss();saveDraft();closed=true;selectionRevision++;openRevision++;selected.accept(0L,false);if(subscription!=null)try{subscription.close();}catch(Exception ignored){}if(groupSubscription!=null)try{groupSubscription.close();}catch(Exception ignored){}updateButtons();}
}
