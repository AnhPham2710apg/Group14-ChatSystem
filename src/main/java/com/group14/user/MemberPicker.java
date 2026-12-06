package com.group14.user;

import com.group14.user.services.SocialClient;
import com.group14.user.services.SocialClient.Person;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;

/** Search people by names; IDs stay inside the typed adapter and selected records. */
final class MemberPicker extends VBox implements AutoCloseable {
    private final SocialClient client;
    private final TextField query=new TextField();
    private final ListView<Person> results=new ListView<>(),selected=new ListView<>();
    private final Label notice=new Label();
    private final Button more=new Button("Tải thêm");
    private final javafx.animation.PauseTransition debounce=new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));
    private long revision;private boolean closed;private String cursor;
    MemberPicker(SocialClient client){
        super(8);this.client=client;setPadding(new Insets(8));setPrefWidth(560);setId("memberPicker");
        query.setPromptText("Tìm tên hoặc tên đăng nhập");query.setId("memberQuery");results.setId("memberResults");selected.setId("selectedMembers");
        results.setPrefHeight(150);selected.setPrefHeight(100);results.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);selected.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        for(var list:List.of(results,selected))list.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Person p,boolean empty){super.updateItem(p,empty);setText(empty||p==null?null:p.fullName()+" · @"+p.username());}});
        var add=new Button("Chọn thành viên");add.setOnAction(e->{for(var p:List.copyOf(results.getSelectionModel().getSelectedItems()))if(selected.getItems().size()<100&&selected.getItems().stream().noneMatch(x->x.userId()==p.userId()))selected.getItems().add(p);});
        var remove=new Button("Bỏ chọn");remove.setOnAction(e->selected.getItems().removeAll(List.copyOf(selected.getSelectionModel().getSelectedItems())));
        getChildren().setAll(query,results,new HBox(8,add,more),new Label("Thành viên đã chọn"),selected,remove,notice);
        query.textProperty().addListener((o,a,b)->{revision++;debounce.playFromStart();});debounce.setOnFinished(e->load(false));more.setOnAction(e->load(true));load(false);
    }
    javafx.collections.ObservableList<Person> selected(){return selected.getItems();}
    List<Integer> ids(){return selected.getItems().stream().map(Person::userId).toList();}
    private void load(boolean append){if(closed||append&&cursor==null)return;long expected=++revision;more.setDisable(true);notice.setText("Đang tìm…");client.list(SocialClient.Directory.SEARCH,query.getText(),false,append?cursor:null).whenCompleteAsync((page,error)->{
        if(closed||expected!=revision)return;if(error!=null){notice.setText("Không tìm được người dùng. Thử đổi từ khóa.");return;}
        if(!append)results.getItems().clear();results.getItems().addAll(page.items());cursor=page.nextCursor();more.setDisable(cursor==null);notice.setText(results.getItems().isEmpty()?"Không có kết quả.":"Có thể giữ Ctrl để chọn nhiều người.");
    },Platform::runLater);}
    @Override public void close(){closed=true;revision++;debounce.stop();}
}
