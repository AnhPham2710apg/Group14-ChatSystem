package com.group14.admin;
import com.group14.preview.anh.*;
import com.group14.preview.khoa.AdminPreviewController;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.*;
/** One navigation shell for the A/B V1 prototypes; no database writes. */
public final class AdminWorkspace extends BorderPane {
 private record Destination(String label, PreviewPage account, int statistics) { public String toString(){return label;} }
 public AdminWorkspace() throws java.io.IOException {
  getStylesheets().add(getClass().getResource("/com/group14/common/styles/components.css").toExternalForm());
  FXMLLoader a=new FXMLLoader(getClass().getResource("/com/group14/preview/anh/preview.fxml"));
  BorderPane accounts=a.load(); accounts.setLeft(null); AnhPreviewController ac=a.getController();
  FXMLLoader b=new FXMLLoader(getClass().getResource("/com/group14/preview/khoa/admin-preview.fxml"));
  BorderPane statistics=b.load(); statistics.setLeft(null); AdminPreviewController bc=b.getController();
  ListView<Destination> menu=new ListView<>();
  menu.setAccessibleText("Các màn hình quản trị");
  for(PreviewPage p:PreviewPage.values()) if(p.ordinal()<=PreviewPage.FRIEND_STATISTICS.ordinal()) menu.getItems().add(new Destination(p.title(),p,-1));
  String[] titles={"Nhóm chat","Báo cáo spam","Đăng ký mới","Hoạt động","Biểu đồ đăng ký","Biểu đồ hoạt động"};
  for(int i=0;i<titles.length;i++)menu.getItems().add(new Destination(titles[i],null,i));
  menu.getStyleClass().add("admin-navigation");
  Label title=new Label("NHÓM 14");title.getStyleClass().add("admin-brand");
  Label subtitle=new Label("Quản trị · Bản xem trước V1");subtitle.setWrapText(true);
  VBox rail=new VBox(16,title,subtitle,menu);rail.getStyleClass().add("admin-shell-rail");rail.setPrefWidth(220);VBox.setVgrow(menu,Priority.ALWAYS);setLeft(rail);
  getStylesheets().add(getClass().getResource("/com/group14/admin/styles/admin-style.css").toExternalForm());
  menu.getSelectionModel().selectedItemProperty().addListener((o,old,d)->{if(d==null)return;if(d.account()!=null){ac.showPage(d.account(),"Có dữ liệu");setCenter(accounts);}else{bc.showPage(d.statistics());setCenter(statistics);}});
  menu.getSelectionModel().selectFirst();
 }
}
