package com.group14.user;

import com.group14.user.services.ChatClient;
import com.group14.user.services.ChatClient.*;
import com.group14.user.services.GroupClient.GroupDetail;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

/** Authenticated DIRECT/GROUP workspace. All I/O lives in typed adapters; callbacks are scoped to this view/selection. */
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
    private final Label groupKeyStatus = new Label();
    private final Button send=new Button("Gửi"),retry=new Button("Thử gửi lại"),older=new Button("Tin cũ hơn"),more=new Button("Thêm hội thoại"),searchMore=new Button("Thêm kết quả");
    private final Map<Long,String> drafts=new HashMap<>();
    private final Map<Long,Pending> pending=new HashMap<>();
    private final TreeMap<Long,Message> rows=new TreeMap<>();
    private final Map<Integer,String> memberNames=new HashMap<>();
    private final Map<Long,Integer> peers=new HashMap<>();
    private com.group14.user.services.SpamClient spam;
    private final Button report=new Button("Báo cáo spam");
    private AutoCloseable subscription,groupSubscription;
    private com.group14.user.services.GroupClient groups;
    private final Map<Long,Integer> groupIds=new HashMap<>();
    private boolean groupSelected,canReadGroupHistory,canSend=true,encrypted;
    private long permissionRevision;
    private Dialog<?> confirmation;
    private long conversation,selectionRevision,listRevision,historyRevision,searchRevision,openRevision;
    private String listCursor,historyCursor,searchCursor,searchQuery;
    private Long searchConversation;
    private boolean closed,visible=true,sending,updatingList,reporting;
    private final List<Conversation> loadedConversations=new ArrayList<>();
    private final TextField conversationFilter=new TextField();
    private final ToggleButton allConversations=new ToggleButton("Tất cả");
    private String conversationType="ALL";
    private Runnable groupNavigation=()->{};
    private javafx.scene.Node assistant;
    private final VBox composer=new VBox(6),retryActions=new VBox(6);
    private final VBox details=new VBox(12);
    private final ScrollPane detailsScroll=new ScrollPane(details);
    private final Label detailName=new Label(),detailType=new Label(),detailMembers=new Label();
    private final Label headerAvatar=new Label("14");
    private static String initials(String name){if(name==null||name.isBlank())return "?";var words=name.strip().split("\\s+");String result=new String(Character.toChars(words[0].codePointAt(0)));if(words.length>1)result+=new String(Character.toChars(words[words.length-1].codePointAt(0)));return result.toUpperCase(Locale.ROOT);}
    private static Button iconButton(String name,String path){var b=new Button();var icon=new javafx.scene.shape.SVGPath();icon.setContent(path);icon.getStyleClass().add("action-icon");b.setGraphic(icon);b.setAccessibleText(name);b.setTooltip(new Tooltip(name));b.getStyleClass().add("ghost-icon-button");return b;}
    public void setGroupNavigation(Runnable action){groupNavigation=action;}
    public void setAssistant(javafx.scene.Node next){if(assistant!=null)composer.getChildren().remove(assistant);assistant=next;composer.getChildren().add(0,next);}
    private boolean matchesFilter(Conversation c,String needle){
        return ("ALL".equals(conversationType)||conversationType.equals(c.type()))
                &&(c.title()==null?"":c.title()).toLowerCase(Locale.ROOT).contains(needle);
    }
    private void filterConversations(){
        var needle=conversationFilter.getText().strip().toLowerCase(Locale.ROOT);
        updatingList=true;
        try{conversations.getItems().setAll(loadedConversations.stream().filter(c->matchesFilter(c,needle)).toList());conversations.getItems().stream().filter(c->c.id()==conversation).findFirst().ifPresent(c->conversations.getSelectionModel().select(c));}finally{updatingList=false;}
    }
    public LiveDirectPane(ChatClient client,int actor,BiConsumer<Long,Boolean> selected,Drafts saved){
        this.client=client;this.actor=actor;this.selected=selected;drafts.putAll(saved.text());saved.pending().forEach(p->pending.put(p.conversation(),p));
        setId("liveDirectChat");getStyleClass().add("live-chat");getStylesheets().add(getClass().getResource("/com/group14/user/styles/user-style.css").toExternalForm());
        conversations.setId("liveConversations");messages.setId("liveMessages");draft.setId("messageInput");query.setId("chatSearch");notice.setId("chatNotice");send.setId("sendMessage");retry.setId("retryMessage");
        title.getStyleClass().add("section-heading");draft.setPromptText("Nhập tin nhắn…");query.setPromptText("Tìm trong cuộc trò chuyện");
        var refresh=iconButton("Tải lại","M20 7v5h-5 M4 17v-5h5 M6 7a7 7 0 0 1 12-1l2 3 M18 17a7 7 0 0 1-12 1l-2-3");
        refresh.setId("refreshChat");
        refresh.setOnAction(e->{refreshConversations(false);if(groupSelected)refreshGroupPermission();else if(conversation>0)loadHistory(false);});
        var create=iconButton("Quản lý nhóm","M12 5v14 M5 12h14");create.setOnAction(e->groupNavigation.run());
        var sideTitle=new Label("Tin nhắn");sideTitle.getStyleClass().add("section-heading");var gap=new Region();HBox.setHgrow(gap,Priority.ALWAYS);
        var heading=new HBox(6,sideTitle,gap,refresh,create);heading.setAlignment(Pos.CENTER_LEFT);
        conversationFilter.setPromptText("Lọc hội thoại đã tải");conversationFilter.setId("conversationFilter");conversationFilter.textProperty().addListener((o,a,b)->filterConversations());
        var segments=new HBox(4);segments.getStyleClass().add("live-segments");var toggleGroup=new ToggleGroup();
        for(String[] filter:new String[][]{{"Tất cả","ALL"},{"Cá nhân","DIRECT"},{"Nhóm","GROUP"}}){var button="ALL".equals(filter[1])?allConversations:new ToggleButton(filter[0]);button.setToggleGroup(toggleGroup);button.setSelected(button==allConversations);button.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(button,Priority.ALWAYS);button.setOnAction(e->{if(!button.isSelected())button.setSelected(true);conversationType=filter[1];filterConversations();});segments.getChildren().add(button);}
        conversations.setPlaceholder(new Label("Chưa có hội thoại phù hợp."));
        var side=new VBox(14,heading,conversationFilter,segments,conversations,more);side.setPrefWidth(270);side.setMinWidth(220);side.setMaxWidth(300);side.getStyleClass().add("user-conversation-sidebar");VBox.setVgrow(conversations,Priority.ALWAYS);setLeft(side);
        more.setOnAction(e->refreshConversations(true));older.setOnAction(e->loadHistory(true));older.getStyleClass().add("text-button");
        var find=new Button("Tìm");var all=new CheckBox("Mọi hội thoại");find.setOnAction(e->search(all.isSelected(),false));query.setOnAction(e->find.fire());searchMore.setOnAction(e->search(all.isSelected(),true));
        var hide=new Button("Ẩn tin đã chọn");hide.setOnAction(e->{var m=messages.getSelectionModel().getSelectedItem();if(m!=null)mutate(client.hide(conversation,m.id()),"Đã ẩn tin ở phía bạn.");});
        var clear=new Button("Xóa lịch sử phía tôi");clear.setOnAction(e->confirmClear());clear.getStyleClass().add("detail-danger");
        results.setId("chatSearchResults");results.setPrefHeight(125);results.setVisible(false);results.setManaged(false);searchMore.setVisible(false);searchMore.setManaged(false);
        results.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null)around(b);});
        var tools=new HBox(8,query,find,all);HBox.setHgrow(query,Priority.ALWAYS);tools.getStyleClass().add("live-search");tools.setVisible(false);tools.setManaged(false);
        var discard=new Button("Bỏ lần gửi");discard.setOnAction(e->{if(sending||!pending.containsKey(conversation))return;confirm("Tin có thể đã tới máy chủ. Bỏ lần gửi đang chờ và tải lại trước khi soạn tin mới?",()->{pending.remove(conversation);loadHistory(false);updateButtons();});});
        var compose=new HBox(8,draft,send);compose.setAlignment(Pos.CENTER_LEFT);compose.getStyleClass().add("composer-box");HBox.setHgrow(draft,Priority.ALWAYS);draft.getStyleClass().add("message-input");send.getStyleClass().add("live-send");send.setAccessibleText("Gửi tin nhắn (Enter)");var sendIcon=new javafx.scene.shape.SVGPath();sendIcon.setContent("M3 3.5l18 8.5-18 8.5 2.8-8.5z");sendIcon.getStyleClass().add("send-icon");send.setGraphic(sendIcon);send.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        retryActions.getChildren().add(new HBox(8,retry,discard));retryActions.getStyleClass().add("context-bar");
        groupKeyStatus.setId("groupKeyStatus");
        groupKeyStatus.setWrapText(true);
        groupKeyStatus.getStyleClass().add("muted");
        showGroupKeyStatus(null);
        composer.getChildren().addAll(retryActions,groupKeyStatus,compose,notice);composer.getStyleClass().add("live-composer");notice.setWrapText(true);notice.getStyleClass().add("muted");
        report.setId("reportSpam");report.setOnAction(e->reportSpam());
        title.getStyleClass().setAll("target-title");headerAvatar.getStyleClass().add("avatar");headerAvatar.getStyleClass().add("live-avatar");
        var subtitle=new Label("Lịch sử và tin nhắn được đồng bộ từ máy chủ");subtitle.getStyleClass().add("muted");var headerText=new VBox(3,title,subtitle);headerText.setMinWidth(0);title.setMinWidth(0);title.setMaxWidth(Double.MAX_VALUE);HBox.setHgrow(headerText,Priority.ALWAYS);
        var searchButton=iconButton("Tìm trong lịch sử","M15 15l6 6 M17 10a7 7 0 1 1-14 0 7 7 0 0 1 14 0");searchButton.setOnAction(e->{boolean show=!tools.isVisible();tools.setVisible(show);tools.setManaged(show);if(show)query.requestFocus();});
        var info=iconButton("Ẩn hoặc hiện thông tin hội thoại","M3 4h18v16H3z M15 4v16");info.setId("toggleChatDetails");info.setOnAction(e->{boolean show=!detailsScroll.isVisible();detailsScroll.setVisible(show);detailsScroll.setManaged(show);});
        var header=new HBox(12,headerAvatar,headerText,searchButton,info);header.setAlignment(Pos.CENTER_LEFT);header.getStyleClass().add("chat-header");
        var history=new VBox(8,tools,results,searchMore,older,messages);VBox.setVgrow(messages,Priority.ALWAYS);history.getStyleClass().add("live-history");
        var body=new BorderPane(history);body.getStyleClass().add("chat-area");body.setTop(header);body.setBottom(composer);setCenter(body);
        detailName.getStyleClass().add("detail-title");detailName.setWrapText(true);detailType.getStyleClass().add("muted");detailMembers.setWrapText(true);
        var detailHeading=new Label("THÔNG TIN HỘI THOẠI");detailHeading.getStyleClass().add("eyebrow");var historyHeading=new Label("LỊCH SỬ TRÒ CHUYỆN");historyHeading.getStyleClass().add("eyebrow");
        var manage=new Button("Quản lý nhóm");manage.setOnAction(e->groupNavigation.run());manage.setMaxWidth(Double.MAX_VALUE);
        for(var button:List.of(hide,clear,report)){button.setMaxWidth(Double.MAX_VALUE);button.getStyleClass().add("detail-button");}
        details.getChildren().addAll(detailName,detailType,new Separator(),detailHeading,detailMembers,manage,new Separator(),historyHeading,hide,clear,report);details.getStyleClass().add("info-panel");
        detailsScroll.setFitToWidth(true);detailsScroll.setPrefWidth(225);detailsScroll.setMinWidth(200);detailsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);detailsScroll.getStyleClass().add("details-scroll");setRight(detailsScroll);
        widthProperty().addListener((o,a,b)->{boolean show=b.doubleValue()>=1000;detailsScroll.setVisible(show);detailsScroll.setManaged(show);});
        messages.getStyleClass().add("live-message-list");messages.setPlaceholder(new Label("Chọn hội thoại để bắt đầu."));
        messages.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Message m,boolean empty){super.updateItem(m,empty);setGraphic(null);setText(null);if(empty||m==null)return;boolean mine=m.sender()==actor;
            var bubble=new Label(m.encrypted()?"Tin mã hóa · Thiết bị này chưa có khóa để đọc.":m.content());
            if(m.encrypted())bubble.getStyleClass().add("encrypted-message-placeholder");
            bubble.setWrapText(true);bubble.maxWidthProperty().bind(v.widthProperty().multiply(.74));bubble.getStyleClass().add(mine?"bubble-sent":"bubble-received");
            var name=new Label(mine?"Bạn":groupSelected?memberNames.getOrDefault(m.sender(),"Thành viên #"+m.sender()):title.getText());name.getStyleClass().add("sender-name");var text=new VBox(4,name,bubble);text.setAlignment(mine?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);
            var row=new HBox(text);row.setAlignment(mine?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);row.getStyleClass().add("message-row");row.prefWidthProperty().bind(v.widthProperty().subtract(32));setGraphic(row);
        }});
        conversations.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Conversation c,boolean empty){super.updateItem(c,empty);setText(null);setGraphic(null);if(empty||c==null)return;
            var avatar=new Label(initials(c.title()));avatar.getStyleClass().addAll("avatar","live-avatar");var name=new Label(c.title());name.getStyleClass().add("conversation-name");name.setMaxWidth(150);var kind=new Label("GROUP".equals(c.type())?"Cuộc trò chuyện nhóm":"Tin nhắn cá nhân");kind.getStyleClass().add("conversation-preview");var copy=new VBox(5,name,kind);HBox.setHgrow(copy,Priority.ALWAYS);var row=new HBox(10,avatar,copy);row.setAlignment(Pos.CENTER_LEFT);if(c.unread()>0){var unread=new Label(Integer.toString(c.unread()));unread.getStyleClass().add("unread-badge");row.getChildren().add(unread);}setGraphic(row);
        }});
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
        choose(id,name,type,null,true);
    }
    private void choose(long id,String name,String type,GroupDetail detail,boolean loadLatest){
        if(id==conversation)return;
        showGroupKeyStatus(null);
        if(!"DIRECT".equals(type)&&(!"GROUP".equals(type)||groups==null||!groupIds.containsKey(id))){
            dismiss();saveDraft();selectionRevision++;historyRevision++;searchRevision++;openRevision++;conversation=0;sending=false;reporting=false;canSend=false;groupSelected=false;canReadGroupHistory=false;encrypted=false;
            rows.clear();messages.getItems().clear();draft.clear();title.setText(name);selected.accept(0L,false);
            notice.setText("Chat nhóm sẽ khả dụng sau khi hoàn tất tích hợp nhóm.");updateButtons();return;
        }
        dismiss();saveDraft();selectionRevision++;historyRevision++;searchRevision++;openRevision++;conversation=id;sending=false;reporting=false;groupSelected="GROUP".equals(type);canSend=!groupSelected;canReadGroupHistory=false;encrypted=false;memberNames.clear();rows.clear();messages.getItems().clear();historyCursor=null;
        results.getItems().clear();results.setVisible(false);results.setManaged(false);searchMore.setVisible(false);searchMore.setManaged(false);
        title.setText(name);headerAvatar.setText(initials(name));detailName.setText(name);detailType.setText(groupSelected?"Cuộc trò chuyện nhóm":"Tin nhắn cá nhân");detailMembers.setText(groupSelected?"Đang tải thành viên…":"Tin nhắn và thao tác lịch sử chỉ áp dụng theo quyền của bạn.");draft.setText(drafts.getOrDefault(id,""));notice.setText(pending.containsKey(id)?"Có tin chưa xác nhận. Dùng Thử gửi lại để giữ nguyên mã gửi.":"Đang tải lịch sử…");
        selected.accept(visible&&!groupSelected?id:0L,false);updateButtons();
        if(groupSelected){
            if(detail==null)refreshGroupPermission();
            else applyGroupPermission(id,detail);
        }
        if(loadLatest&&!groupSelected)loadHistory(false);
    }
    private void refreshConversations(boolean append){
        if(closed || append&&listCursor==null)return;long expected=++listRevision;
        client.conversations(append?listCursor:null).whenCompleteAsync((page,error)->{
            if(closed||expected!=listRevision)return;if(error!=null){failed(error);return;}
            var values=new LinkedHashMap<Long,Conversation>();if(append)loadedConversations.forEach(c->values.put(c.id(),c));page.items().forEach(c->values.put(c.id(),c));
            page.items().forEach(c->{if(c.peerUserId()!=null)peers.put(c.id(),c.peerUserId());if(c.groupId()!=null)groupIds.put(c.id(),c.groupId());});
            updatingList=true;
            try{loadedConversations.clear();loadedConversations.addAll(values.values());filterConversations();}
            finally{updatingList=false;}
            listCursor=page.cursor();more.setDisable(listCursor==null);updateButtons();
        },Platform::runLater);
    }
    private void refreshGroupPermission(){
        if(closed||!groupSelected||groups==null)return;long id=conversation,view=selectionRevision,request=++permissionRevision;Integer group=groupIds.get(id);if(group==null)return;
        canSend=false;canReadGroupHistory=false;historyRevision++;selected.accept(0L,encrypted);updateButtons();
        if(encrypted)showGroupKeyStatus("Đang kiểm tra quyền và trạng thái khóa nhóm…");
        groups.group(group).whenCompleteAsync((detail,error)->{
            if(stale(id,view)||request!=permissionRevision)return;
            if(error!=null){memberNames.clear();detailMembers.setText("Không thể tải thông tin nhóm. Hãy kiểm tra quyền và thử lại.");canSend=false;historyRevision++;searchRevision++;rows.clear();messages.getItems().clear();results.getItems().clear();dismiss();showGroupKeyStatus(null);notice.setText("Không tải được quyền nhóm. Dùng Tải lại để thử tiếp.");selected.accept(0L,encrypted);updateButtons();return;}
            applyGroupPermission(id,detail);
            loadHistory(false);
        },Platform::runLater);
    }
    private void applyGroupPermission(long id,GroupDetail detail){
        memberNames.clear();detail.members().forEach(m->memberNames.put(m.userId(),m.fullName()));messages.refresh();
        detailMembers.setText(detail.members().stream().map(m->m.fullName()+" · "+switch(m.role()){case "OWNER"->"Chủ nhóm";case "ADMIN"->"Quản trị viên";default->"Thành viên";}).collect(java.util.stream.Collectors.joining("\n\n")));
        encrypted=detail.group().encrypted();
        canReadGroupHistory=true;
        var activeMember = detail.members().stream().filter(m->m.userId()==actor&&m.active()).findFirst();
        boolean writable = detail.group().closedAt()==null&&activeMember.isPresent();
        canSend=!encrypted&&writable;
        detailType.setText(encrypted ? "Cuộc trò chuyện nhóm · Mã hóa" : "Cuộc trò chuyện nhóm");
        selected.accept(visible&&canSend?id:0L,encrypted);updateButtons();
        if(encrypted && writable){
            boolean owner = "OWNER".equals(activeMember.orElseThrow().role());
            showGroupKeyStatus(owner
                    ? "Nhóm mã hóa chưa có khóa khả dụng trên thiết bị này. Bản nháp được giữ trong phiên hiện tại."
                    : "Nhóm mã hóa đang chờ chủ nhóm cấp khóa. Bản nháp được giữ trong phiên hiện tại.");
        } else {
            showGroupKeyStatus(null);
        }
        if(!writable)notice.setText("Nhóm đã đóng hoặc không còn quyền gửi.");
    }

    private void showGroupKeyStatus(String status){
        groupKeyStatus.setText(status == null ? "" : status);
        groupKeyStatus.setVisible(status != null);
        groupKeyStatus.setManaged(status != null);
    }

    private void loadHistory(boolean append){
        if(closed||conversation<=0||groupSelected&&!canReadGroupHistory||append&&historyCursor==null)return;
        long id=conversation,view=selectionRevision,request=++historyRevision;
        client.history(id,append?historyCursor:null).whenCompleteAsync((page,error)->{
            if(stale(id,view)||request!=historyRevision)return;if(error!=null){failed(error);return;}
            if(!append)rows.clear();page.items().forEach(m->rows.put(m.id(),m));messages.getItems().setAll(rows.values());historyCursor=page.cursor();older.setDisable(historyCursor==null);
            if (encrypted) {
                if (groupKeyStatus.isVisible()) {
                    notice.setText(rows.isEmpty() ? "Chưa có tin nhắn hiển thị." : "Đã tải lịch sử theo quyền của bạn.");
                }
            } else if (!groupSelected || canSend) {
                notice.setText(pending.containsKey(id)?"Có tin chưa xác nhận. Bạn có thể thử gửi lại.":rows.isEmpty()?"Chưa có tin nhắn. Gửi tin đầu tiên để bắt đầu.":"Đã tải lịch sử.");
            }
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
    private void updateButtons(){retryActions.setVisible(pending.containsKey(conversation));retryActions.setManaged(pending.containsKey(conversation));send.setDisable(closed||!canSend||conversation<=0||sending||draft.getText().isBlank()||pending.containsKey(conversation));retry.setDisable(closed||!canSend||sending||!pending.containsKey(conversation));report.setDisable(closed||groupSelected||reporting||spam==null||conversation<=0||!peers.containsKey(conversation));}
    private record Report(String reason,String detail){}
    private void reportSpam(){
        Integer peer=peers.get(conversation);if(closed||groupSelected||reporting||spam==null||peer==null||conversation<=0)return;
        dismiss();long id=conversation,view=selectionRevision;var dialog=new Dialog<Report>();dialog.setTitle("Báo cáo spam");dialog.initOwner(getScene().getWindow());dialog.getDialogPane().setId("spamReportDialog");
        var reason=new ComboBox<String>();reason.getItems().setAll("SPAM","HARASSMENT","SCAM","OTHER");reason.setValue("SPAM");reason.setId("spamReason");
        reason.setConverter(new javafx.util.StringConverter<>(){public String toString(String v){return v==null?"":switch(v){case "SPAM"->"Tin rác";case "HARASSMENT"->"Quấy rối";case "SCAM"->"Lừa đảo";default->"Khác";};}public String fromString(String v){throw new UnsupportedOperationException();}});
        var detail=new TextArea();detail.setPromptText("Mô tả tối đa 500 ký tự");detail.setPrefRowCount(3);detail.setId("spamDetail");var validation=new Label();validation.setWrapText(true);
        dialog.getDialogPane().setContent(new VBox(8,new Label("Báo cáo người đang trò chuyện"),reason,detail,validation));var submit=new ButtonType("Gửi báo cáo",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().setAll(submit,ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(submit).addEventFilter(javafx.event.ActionEvent.ACTION,e->{if(detail.getText().codePointCount(0,detail.getText().length())>500||"OTHER".equals(reason.getValue())&&detail.getText().isBlank()){validation.setText("Vui lòng nhập mô tả hợp lệ, tối đa 500 ký tự.");e.consume();}});
        dialog.setResultConverter(b->b==submit?new Report(reason.getValue(),detail.getText()):null);com.group14.common.ui.AppDialogs.prepare(dialog,getScene().getWindow());confirmation=dialog;
        dialog.setOnHidden(e->{if(confirmation!=dialog)return;confirmation=null;var value=dialog.getResult();if(value==null||stale(id,view))return;reporting=true;updateButtons();spam.report(peer,value.reason(),value.detail()).whenCompleteAsync((reportId,error)->{if(stale(id,view))return;reporting=false;updateButtons();if(error!=null)failed(error);else notice.setText("Đã gửi báo cáo #"+reportId+". Quản trị viên sẽ xem xét.");},Platform::runLater);});dialog.show();
    }
    private void mutate(CompletableFuture<Void> action,String success){long id=conversation,view=selectionRevision;action.whenCompleteAsync((v,e)->{if(stale(id,view))return;if(e!=null){failed(e);return;}notice.setText(success);loadHistory(false);refreshConversations(false);},Platform::runLater);}
    private void confirmClear(){
        if(conversation<=0)return;
        long id=conversation;
        confirm("Xóa toàn bộ lịch sử phía bạn đến thời điểm xác nhận?",()->mutate(client.clear(id),"Đã xóa lịch sử phía bạn."));
    }
    private void confirm(String text,Runnable action){dismiss();long id=conversation,view=selectionRevision;var dialog=new Alert(Alert.AlertType.CONFIRMATION,text,ButtonType.CANCEL,ButtonType.OK);com.group14.common.ui.AppDialogs.prepare(dialog,getScene().getWindow());confirmation=dialog;dialog.setOnHidden(e->{if(confirmation!=dialog)return;confirmation=null;if(!stale(id,view)&&dialog.getResult()==ButtonType.OK)action.run();});dialog.show();}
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
        long request=++openRevision,search=searchRevision;
        var target=loadedConversations.stream().filter(c->c.id()==hit.conversation()).findFirst().orElse(null);
        if(target!=null||hit.conversation()==conversation){openHit(hit,target,request,search);return;}
        findHitConversation(hit,null,request,search);
    }
    private boolean staleHit(long request,long search){return closed||!visible||request!=openRevision||search!=searchRevision;}
    private void findHitConversation(Hit hit,String cursor,long request,long search){
        client.conversations(cursor).whenCompleteAsync((page,error)->{
            if(staleHit(request,search))return;
            if(error!=null){failed(error);return;}
            var target=page.items().stream().filter(c->c.id()==hit.conversation()).findFirst().orElse(null);
            if(target!=null)openHit(hit,target,request,search);
            else if(page.cursor()!=null)findHitConversation(hit,page.cursor(),request,search);
            else notice.setText("Không tìm thấy hội thoại hoặc bạn không còn quyền truy cập.");
        },Platform::runLater);
    }
    private void openHit(Hit hit,Conversation target,long request,long search){
        boolean switching=hit.conversation()!=conversation;
        if (!switching && groupSelected && !canReadGroupHistory) return;
        boolean group=switching&&target!=null&&"GROUP".equals(target.type());
        if(group&&(groups==null||target.groupId()==null)){notice.setText("Không thể mở hội thoại nhóm này.");return;}
        CompletableFuture<GroupDetail> permission=group?groups.group(target.groupId()):CompletableFuture.completedFuture(null);
        long history=switching?historyRevision:++historyRevision;
        permission.whenCompleteAsync((detail,permissionError)->{
            if(staleHit(request,search))return;
            if(permissionError!=null){failed(permissionError);return;}
            client.around(hit.conversation(),hit.message()).whenCompleteAsync((items,error)->{
                if(staleHit(request,search)||!switching&&history!=historyRevision)return;
                if(error!=null){failed(error);return;}
                if(target!=null){
                    if(loadedConversations.stream().noneMatch(c->c.id()==target.id()))loadedConversations.add(target);
                    if(target.peerUserId()!=null)peers.put(target.id(),target.peerUserId());
                    if(group)groupIds.put(target.id(),target.groupId());
                    if(!matchesFilter(target,conversationFilter.getText().strip().toLowerCase(Locale.ROOT))){
                        conversationType="ALL";
                        allConversations.getToggleGroup().selectToggle(allConversations);
                        conversationFilter.clear();
                    }
                    choose(target.id(),target.title(),target.type(),detail,false);
                    filterConversations();
                }
                rows.clear();items.forEach(m->rows.put(m.id(),m));messages.getItems().setAll(rows.values());
                historyCursor=rows.isEmpty()?null:Long.toString(rows.firstKey());older.setDisable(historyCursor==null);
                for(var m:items)if(m.id()==hit.message()){messages.getSelectionModel().select(m);messages.scrollTo(m);break;}
                if(!groupSelected||canSend)notice.setText("Đã mở đoạn tin nhắn.");
            },Platform::runLater);
        },Platform::runLater);
    }
    private void failed(Throwable error){while(error.getCause()!=null)error=error.getCause();notice.setText(error.getMessage()==null?"Không thể kết nối. Vui lòng đăng nhập lại.":error.getMessage());}
    @Override public void close(){if(closed)return;dismiss();saveDraft();closed=true;selectionRevision++;openRevision++;selected.accept(0L,false);if(subscription!=null)try{subscription.close();}catch(Exception ignored){}if(groupSubscription!=null)try{groupSubscription.close();}catch(Exception ignored){}updateButtons();}
}
