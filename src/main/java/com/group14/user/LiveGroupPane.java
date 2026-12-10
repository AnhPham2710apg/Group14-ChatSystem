package com.group14.user;

import com.group14.common.ui.AppDialogs;
import com.group14.user.services.AccountClient;
import com.group14.user.services.GroupClient;
import com.group14.user.services.GroupClient.Group;
import com.group14.user.services.GroupClient.Member;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Live group dialogs for the authenticated user. */
final class LiveGroupPane extends SplitPane implements AutoCloseable {
    private record NewGroup(String name, List<Integer> members) {}

    private final GroupClient client;
    private final com.group14.user.services.SocialClient people;
    private final int actorId;
    private final ListView<Group> groups = new ListView<>();
    private final ListView<Member> members = new ListView<>();
    private final Label status = new Label();
    private final Label title = new Label("Chọn một nhóm");
    private final Button more = new Button("Tải thêm nhóm");
    private final Button rename = new Button("Đổi tên");
    private final Button add = new Button("Thêm thành viên");
    private final Button remove = new Button("Loại thành viên");
    private final Button role = new Button("Đổi quyền admin");
    private final Button leave = new Button("Rời nhóm");
    private final AutoCloseable subscription;
    private Group current;
    private String actorRole;
    private String nextCursor;
    private int listRequest;
    private int detailRequest;
    private Dialog<?> activeDialog;
    private boolean closed;
    private boolean changing;
    private boolean updatingList;

    LiveGroupPane(AccountClient account, int actorId) {
        this.client = new GroupClient(account);
        this.people=new com.group14.user.services.SocialClient(account);
        this.actorId = actorId;
        getStyleClass().add("live-groups");getStylesheets().add(getClass().getResource("/com/group14/user/styles/user-style.css").toExternalForm());title.getStyleClass().add("section-heading");
        groups.setId("liveGroups");
        members.setId("liveGroupMembers");
        title.setId("liveGroupTitle");
        members.setCellFactory(list->new javafx.scene.control.ListCell<>(){
            @Override protected void updateItem(Member member,boolean empty){super.updateItem(member,empty);setText(empty||member==null?null:member.fullName()+" (@"+member.username()+") · "+com.group14.common.ui.ChoiceLabels.text(member.role()));}
        });
        Button create = new Button("Tạo nhóm");
        create.getStyleClass().add("primary");
        remove.getStyleClass().add("danger-outline");
        leave.getStyleClass().add("danger-outline");
        title.setWrapText(true);
        groups.setPlaceholder(new Label("Chưa có nhóm nào."));
        members.setPlaceholder(new Label("Chọn một nhóm để xem thành viên."));
        Button refresh = new Button("Làm mới");
        create.setOnAction(event -> openCreate());
        refresh.setOnAction(event -> loadGroups(null, selectedId()));
        more.setOnAction(event -> loadGroups(nextCursor, selectedId()));
        rename.setOnAction(event -> changeName());
        add.setOnAction(event -> addMembers());
        remove.setOnAction(event -> {
            Member target = members.getSelectionModel().getSelectedItem();
            if (current != null && target != null) {
                perform(client.removeMember(current.groupId(), target.userId()));
            }
        });
        role.setOnAction(event -> {
            Member target = members.getSelectionModel().getSelectedItem();
            if (current != null && target != null) {
                String next = "ADMIN".equals(target.role()) ? "MEMBER" : "ADMIN";
                perform(client.setRole(current.groupId(), target.userId(), next));
            }
        });
        leave.setOnAction(event -> leaveGroup());
        groups.getSelectionModel().selectedItemProperty().addListener((observable, oldGroup, group) -> {
            if (!updatingList) {
                loadDetail(group);
            }
        });
        members.getSelectionModel().selectedItemProperty().addListener((observable, oldMember, member) -> updateButtons());
        var left = new VBox(8, new javafx.scene.layout.FlowPane(8,8,create,refresh), groups, more);
        var right = new VBox(8, title, members, new javafx.scene.layout.FlowPane(8,8,rename,add,remove,role,leave), status);
        VBox.setVgrow(groups, javafx.scene.layout.Priority.ALWAYS);
        VBox.setVgrow(members, javafx.scene.layout.Priority.ALWAYS);
        left.getStyleClass().add("live-group-sidebar");right.getStyleClass().add("live-group-content");
        left.setPadding(new Insets(20));
        right.setPadding(new Insets(20));
        status.setWrapText(true);
        getItems().addAll(left, right);
        setDividerPositions(.3);
        subscription = account.subscribe("GROUP.CHANGED", event -> {
            int groupId = event.get("groupId").getAsInt();
            Integer selected = selectedId();
            if (Integer.valueOf(groupId).equals(selected)) {
                clearDetail();
            }
            loadGroups(null, selected);
        });
        updateButtons();
        loadGroups(null, null);
    }

    private Integer selectedId() {
        Group selected = groups.getSelectionModel().getSelectedItem();
        return selected == null ? null : selected.groupId();
    }

    private void loadGroups(String cursor, Integer preferred) {
        int request = ++listRequest;
        more.setDisable(true);
        client.groups(cursor).whenCompleteAsync((page, error) -> {
            if (closed || request != listRequest) {
                return;
            }
            if (error != null) {
                status.setText(message(error));
                more.setDisable(nextCursor == null);
                return;
            }
            updatingList = true;
            try {
                if (cursor == null) {
                    groups.getItems().setAll(page.items());
                } else {
                    groups.getItems().addAll(page.items());
                }
                Group selected = groups.getItems().stream()
                        .filter(group -> Integer.valueOf(group.groupId()).equals(preferred))
                        .findFirst().orElse(null);
                if (selected == null) {
                    groups.getSelectionModel().clearSelection();
                } else {
                    groups.getSelectionModel().select(selected);
                }
            } finally {
                updatingList = false;
            }
            loadDetail(groups.getSelectionModel().getSelectedItem());
            nextCursor = page.nextCursor();
            more.setDisable(nextCursor == null);
        }, Platform::runLater);
    }

    private void loadDetail(Group selected) {
        clearDetail();
        int request = detailRequest;
        if (selected == null) {
            return;
        }
        title.setText(selected.name());
        client.group(selected.groupId()).whenCompleteAsync((detail, error) -> {
            if (closed || request != detailRequest) {
                return;
            }
            if (error != null) {
                title.setText("Nhóm không khả dụng");
                status.setText(message(error));
                return;
            }
            current = detail.group();
            title.setText(current.name() + (current.closedAt() == null ? "" : " · Đã đóng"));
            members.getItems().setAll(detail.members());
            actorRole = detail.members().stream().filter(member -> member.userId() == actorId && member.active())
                    .map(Member::role).findFirst().orElse(null);
            updateButtons();
        }, Platform::runLater);
    }

    private void clearDetail() {
        detailRequest++;
        current = null;
        actorRole = null;
        title.setText("Chọn một nhóm");
        members.getItems().clear();
        updateButtons();
    }

    private void updateButtons() {
        boolean canEdit = !changing && current != null && current.closedAt() == null && actorRole != null;
        rename.setDisable(!canEdit);
        add.setDisable(!canEdit);
        leave.setDisable(!canEdit);
        Member target = members.getSelectionModel().getSelectedItem();
        boolean other = target != null && target.userId() != actorId && !"OWNER".equals(target.role());
        boolean owner = "OWNER".equals(actorRole);
        remove.setDisable(!canEdit || !other || !(owner || "ADMIN".equals(actorRole) && "MEMBER".equals(target.role())));
        role.setDisable(!canEdit || !other || !owner || (!target.active() && !"ADMIN".equals(target.role())));
    }

    private void perform(CompletableFuture<?> operation) {
        changing = true;
        updateButtons();
        status.setText("Đang cập nhật nhóm…");
        operation.whenCompleteAsync((response, error) -> {
            if (closed) {
                return;
            }
            changing = false;
            status.setText(error == null ? "Đã cập nhật nhóm." : message(error));
            updateButtons();
            loadGroups(null, selectedId());
        }, Platform::runLater);
    }

    private void openCreate() {
        openCreate(null);
    }
    void openCreate(com.group14.user.services.SocialClient.Person initial) {
        if(closed||changing||activeDialog!=null||getScene()==null)return;
        try(var picker=new MemberPicker(people)){
            if(initial!=null&&initial.userId()>0&&initial.userId()!=actorId)picker.selected().add(initial);
            var dialog=new Dialog<NewGroup>();dialog.setTitle("Tạo nhóm chat");dialog.getDialogPane().setId("createGroupDialog");
            var name=new TextField();name.setId("newGroupName");name.setPromptText("Tên nhóm");
            dialog.getDialogPane().setContent(new VBox(8,new Label("Tên nhóm"),name,picker));
            var create=new ButtonType("Tạo nhóm",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().setAll(create,ButtonType.CANCEL);
            dialog.getDialogPane().lookupButton(create).disableProperty().bind(name.textProperty().isEmpty().or(javafx.beans.binding.Bindings.isEmpty(picker.selected())));
            dialog.setResultConverter(button->button==create?new NewGroup(name.getText(),picker.ids()):null);
            showDialog(dialog).ifPresent(entry->client.createGroup(entry.name(),entry.members()).whenCompleteAsync((group,error)->{
                if(closed)return;status.setText(error==null?"Đã tạo nhóm.":message(error));if(error==null)loadGroups(null,group.groupId());
            },Platform::runLater));
        }
    }

    private void changeName() {
        Group selected = current;
        var dialog = new TextInputDialog(selected.name());
        dialog.setTitle("Đổi tên nhóm");
        dialog.setHeaderText(null);
        dialog.setContentText("Tên nhóm");
        showDialog(dialog)
                .filter(name -> !name.isBlank())
                .ifPresent(name -> perform(client.renameGroup(selected.groupId(), name)));
    }

    private void addMembers() {
        Group selected=current;
        try(var picker=new MemberPicker(people)){
            var dialog=new Dialog<List<Integer>>();dialog.setTitle("Thêm thành viên");dialog.getDialogPane().setId("addMembersDialog");dialog.getDialogPane().setContent(picker);
            var add=new ButtonType("Thêm",ButtonBar.ButtonData.OK_DONE);dialog.getDialogPane().getButtonTypes().setAll(add,ButtonType.CANCEL);
            dialog.getDialogPane().lookupButton(add).disableProperty().bind(javafx.beans.binding.Bindings.isEmpty(picker.selected()));
            dialog.setResultConverter(button->button==add?picker.ids():null);showDialog(dialog).ifPresent(ids->perform(client.addMembers(selected.groupId(),ids)));
        }
    }

    private void leaveGroup() {
        Group selected = current;
        Integer successor = null;
        if ("OWNER".equals(actorRole)) {
            // Use a label map so the automatic option isn't a real account.
            java.util.Map<String, Integer> options = new java.util.LinkedHashMap<>();
            options.put("Tự chọn người kế nhiệm", null);
            members.getItems().stream().filter(member -> member.userId() != actorId && member.active())
                    .forEach(member -> options.put(member.toString(), member.userId()));
            var dialog = new ChoiceDialog<>("Tự chọn người kế nhiệm", options.keySet());
            dialog.setTitle("Rời nhóm");
            dialog.setHeaderText("Chọn người kế nhiệm trước khi rời nhóm");
            var choice = showDialog(dialog);
            if (choice.isEmpty()) {
                return;
            }
            successor = options.get(choice.get());
        } else {
            var confirmation = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION, "Rời nhóm " + selected.name() + "?",
                    ButtonType.OK, ButtonType.CANCEL);
            if (showDialog(confirmation).orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }
        perform(client.leaveGroup(selected.groupId(), successor));
    }

    private <T> java.util.Optional<T> showDialog(Dialog<T> dialog){
        activeDialog=dialog;
        try{return AppDialogs.prepare(dialog,owner()).showAndWait();}
        finally{if(activeDialog==dialog)activeDialog=null;}
    }

    private Window owner() {
        return getScene().getWindow();
    }

    static String message(Throwable error) {
        while (error instanceof CompletionException && error.getCause() != null) {
            error = error.getCause();
        }
        return error.getMessage() != null ? error.getMessage() : "Không thể hoàn tất yêu cầu.";
    }

    @Override
    public void close() {
        closed = true;
        if(activeDialog!=null){var previous=activeDialog;activeDialog=null;previous.close();}
        try {
            subscription.close();
        } catch (Exception unexpected) {
            System.err.println("Group subscription could not be closed.");
        }
    }
}
