package com.group14.preview.anh;

import java.util.List;
import javafx.scene.Node;
import javafx.scene.layout.*;

/** Equal columns shared by forms and filters; reading order is preserved on resize. */
public final class PreviewLayout {
    private PreviewLayout() {}

    public static GridPane fields(int maximumColumns, Node... fields) {
        GridPane grid = new GridPane();
        grid.getChildren().addAll(fields);
        configure(grid, maximumColumns);
        return grid;
    }

    public static void configure(GridPane grid, int maximumColumns) {
        grid.setHgap(16); grid.setVgap(14);
        Runnable arrange = () -> {
            List<Node> fields = grid.getChildren().stream().filter(Node::isManaged).toList();
            double minimumColumnWidth = maximumColumns == 3 ? 180 : 220;
            int columns = Math.max(1, Math.min(Math.min(maximumColumns, fields.size()),
                (int) ((grid.getWidth() + 16) / (minimumColumnWidth + 16))));
            grid.getColumnConstraints().clear();
            for (int i = 0; i < columns; i++) {
                ColumnConstraints column = new ColumnConstraints();
                column.setPercentWidth(100.0 / columns);
                column.setHgrow(Priority.ALWAYS); column.setFillWidth(true);
                grid.getColumnConstraints().add(column);
            }
            for (int i = 0; i < fields.size(); i++) {
                Node field = fields.get(i);
                GridPane.setColumnIndex(field, i % columns); GridPane.setRowIndex(field, i / columns);
                GridPane.setColumnSpan(field, maximumColumns == 3 && i == fields.size() - 1
                    && fields.size() % columns == 1 ? columns : 1);
                GridPane.setHgrow(field, Priority.ALWAYS);
                GridPane.setValignment(field, javafx.geometry.VPos.TOP);
                if (field instanceof Region region) { region.setMinWidth(0); region.setMaxWidth(Double.MAX_VALUE); }
            }
        };
        grid.widthProperty().addListener((o, before, after) -> arrange.run());
        grid.getChildren().forEach(node -> node.managedProperty().addListener((o, before, after) -> arrange.run()));
        arrange.run();
    }
}
