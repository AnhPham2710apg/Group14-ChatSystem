package com.group14.common.ui;

import javafx.collections.ListChangeListener;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/** Readable columns first; a narrow viewport scrolls instead of crushing every column. */
public final class TableSizing {
    private TableSizing() {}

    public static void install(TableView<?> table) {
        // Keep headers, at least two readable rows and the horizontal bar usable.
        // The surrounding page scrolls vertically on short windows.
        table.setMinHeight(180);
        table.widthProperty().addListener((o,before,after)->resize(table));
        table.getColumns().addListener((ListChangeListener<TableColumn<?,?>>) change->resize(table));
        resize(table);
    }

    public static void column(TableColumn<?,?> column,String key) {
        double preferred=switch(key) {
            case "userId","loginId","reportId","groupId" -> 76;
            case "email" -> 248;
            case "fullName","name" -> 200;
            case "username","attemptedUsername","reporterUsername","reportedUsername" -> 176;
            case "createdAt","loginTime","closedAt","processedAt" -> 224;
            case "status","encrypted" -> 116;
            case "role","reasonCode" -> 148;
            case "reasonDetail" -> 280;
            default -> 160;
        };
        var heading=new Text(column.getText());
        heading.setFont(Font.font("Segoe UI",FontWeight.BOLD,13));
        // Header and cells use 16px horizontal padding; leave room for header affordances.
        double readable=Math.max(preferred,Math.ceil(heading.getLayoutBounds().getWidth())+40);
        column.setMinWidth(readable);
        column.setPrefWidth(readable);
        column.setMaxWidth(Math.max(readable,key.endsWith("Id")?100:preferred*1.65));
    }

    private static void resize(TableView<?> table) {
        double needed=table.getVisibleLeafColumns().stream().mapToDouble(TableColumn::getMinWidth).sum()+20;
        if(table.getWidth()<needed) {
            table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        } else {
            table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        }
    }
}
