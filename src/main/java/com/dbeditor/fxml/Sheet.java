package com.dbeditor.fxml;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.dbeditor.model.Column;

import javafx.geometry.Bounds;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;

/**
 * Custom JavaFX sheet.
 */
public class Sheet extends ScrollPane {

    // private static final String HEADER_STYLE = "-fx-background-color: #e9edf2; -fx-border-color: #c5cbd2; -fx-border-width: 0 1 1 0;";
    // private static final String SUBHEADER_STYLE = "-fx-background-color: #f3f5f7; -fx-border-color: #c5cbd2; -fx-border-width: 0 1 1 0;";

    private final GridPane grid = new GridPane();

    private final List<SheetHeaderCell> headers = new ArrayList<>();
    private boolean hasHeader = false;
    private final List<SheetHeaderCell> subHeaders = new ArrayList<>();
    private boolean hasSubHeader = false;
    private boolean hasRowNumber = false;

    private final List<SheetColumn<? extends Constable>> sheetColumns = new ArrayList<>();
    private int rowNumber = 0;

    // TODO: private final List<Double> widthPercent = new ArrayList<>();

    public Sheet(SheetColumn<? extends Constable>... sheetColumns) {
        this.sheetColumns.addAll(Arrays.asList(sheetColumns));

        // TODO: style

        super.setContent(this.grid);
        super.setHbarPolicy(ScrollBarPolicy.NEVER);
        super.setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
        super.setFocusTraversable(false);
        // super.setFitToWidth(true);

        this.grid.prefWidthProperty().bind(super.widthProperty());
        this.grid.prefHeightProperty().bind(super.heightProperty());

        // TODO:
        // super.hvalueProperty().addListener((o, a, b) -> this.updateHeaderPos());
        // super.vvalueProperty().addListener((o, a, b) -> this.updateHeaderPos());
        // super.viewportBoundsProperty().addListener((o, a, b) -> this.updateHeaderPos());
        // this.grid.widthProperty().addListener((o, a, b) -> this.updateHeaderPos());
        // this.grid.heightProperty().addListener((o, a, b) -> this.updateHeaderPos());
    
        this.initializeHeaders();
        this.initializeColumns();
        this.render();
    }

    // ****************************************************************
    //                          initialization                         
    // ****************************************************************
    private void initializeHeaders() {
        for (SheetColumn<?> column : this.sheetColumns) {
            this.headers.add(this.createHeader(column.columnType.getSimpleName(), true));
            this.subHeaders.add(this.createHeader("", false));
        }
    }

    private void initializeColumns() {
        // TODO: ==============================================================================================================
        double percent = 100.0 / this.sheetColumns.size();

        // for (int i = 0; i < this.sheetColumns.size(); i++) {
        //     ColumnConstraints constraints = new ColumnConstraints();
        //     constraints.setPercentWidth(percent);
        //     constraints.setMinWidth(100);
        //     constraints.setHgrow(Priority.ALWAYS);
        //     this.grid.getColumnConstraints().add(constraints);
        // }

        // this.grid.setMinWidth(this.sheetColumns.size() * 100.0);
    }

    private void render() {
        this.grid.getChildren().clear();

        for (int column = 0; column < this.sheetColumns.size(); column++) {
            if (this.hasHeader) {
                this.grid.add(this.headers.get(column).container, column, 0);

                if (this.hasSubHeader) {
                    this.grid.add(this.subHeaders.get(column).container, column, 1);
                }
            }
        }

        int firstColumn = this.hasRowNumber ? 1 : 0;
        int firstRow = this.hasHeader ? (this.hasSubHeader ? 2 : 1) : 0;

        if (this.hasRowNumber) {
            for (int row = 0; row < this.rowNumber; row++) {
                this.grid.add(new Label(String.valueOf(row)), 0, firstRow + row);
            }
        }

        for (int column = 0; column < this.sheetColumns.size(); column++) {
            SheetColumn<? extends Constable> sheetColumn = this.sheetColumns.get(column);
            for (int row = 0; row < this.rowNumber; row++) {
                StackPane container = sheetColumn.getCellContainer(row);
                // TODO: set size (width percent)
                this.grid.add(container, firstColumn + column, firstRow + row);
            }
        }

        this.updateHeaderPos();
    }

    private SheetHeaderCell createHeader(String text, boolean primary) {
        // TODO: style

        Label label = new Label(text);
        // label.setMaxWidth(Double.MAX_VALUE);
        // label.setStyle(primary ? "-fx-font-weight: bold;" : "-fx-font-size: 11px; -fx-text-fill: #606a75;");

        StackPane container = new StackPane(label);
        // container.setAlignment(Pos.CENTER_LEFT);
        // container.setPadding(new Insets(6, 8, 6, 8));
        // container.setMinHeight(32);
        // container.setMaxWidth(Double.MAX_VALUE);
        // container.setStyle(primary ? Sheet.HEADER_STYLE : Sheet.SUBHEADER_STYLE);

        return new SheetHeaderCell(label, container);
    }

    // *********************************************************
    //                          headers                         
    // *********************************************************
    public void setHeaders(String... names) {
        this.createHeader(() -> this.hasHeader = true, this.headers, names);
    }

    /**
     * si il n'y a pas de header, créer un header au lieu d'un subheader
     */
    public void setSubHeaders(String... names) {
        if (!this.hasHeader) {
            this.setHeaders(names);
            return;
        }

        this.createHeader(() -> this.hasSubHeader = true, this.subHeaders, names);
    }

    private void createHeader(Runnable setHeadConf, List<SheetHeaderCell> hList, String[] names) {
        this.validateHeaderCount(names);
        setHeadConf.run();

        for (int i = 0; i < names.length; i++) {
            hList.get(i).label.setText(names[i] == null ? "" : names[i]);
        }

        this.render();
    }

    // TODO: a vérifier si ca fonctionne
    /**
     * Garde les headers visibles pendant le défilement.
     */
    private void updateHeaderPos() {
        Bounds vp = super.getViewportBounds();
        if (vp == null) {
            return;
        }

        double dy = Math.max(0, grid.getHeight() - vp.getHeight()) * super.getVvalue();

        // TODO: if hasRowNumber

        if (this.hasHeader) {
            for (SheetHeaderCell h : this.headers) {
                h.container.setTranslateY(dy);
            }

            if (this.hasSubHeader) {
                for (SheetHeaderCell h : this.subHeaders) {
                    // TODO: il va manquer un déplacement pour ne pas être sur la même place que le header
                    h.container.setTranslateY(dy);
                }
            }
        }
    }

    // ******************************************************
    //                          rows                         
    // ******************************************************
    public void showRowNumber() {
        this.hasRowNumber = true;
        this.render();
    }

    /**
     * Adds an empty row.
     */
    public void addRow() {
        this.rowNumber++;

        for (SheetColumn<? extends Constable> column : this.sheetColumns) {
            column.addRow();
        }

        this.render();
    }

    public void addRow(Constable... values) {
        if (values == null) {
            throw new IllegalArgumentException("Values cannot be null.");
        }

        if (values.length != this.sheetColumns.size()) {
            throw new IllegalArgumentException("Not the same number of values as this sheet.");
        }

        this.rowNumber++;

        for (int i = 0; i < this.sheetColumns.size(); i++) {
            this.sheetColumns.get(i).addRow(values[i]);
        }

        this.render();
    }

    public void removeRow(int row) {
        if (row < 0 || row >= this.rowNumber) {
            throw new IndexOutOfBoundsException("Invalid row index: " + row);
        }

        this.rowNumber--;
        
        for (SheetColumn<?> column : this.sheetColumns) {
            column.removeRow(row);
        }

        this.render();
    }

    public Integer getSelectedRow() {
        // TODO:
        return null;
    }

    // ******************************************************************
    //                          public value api                         
    // ******************************************************************
    public List<List<? extends Constable>> getValues() {
        List<List<Constable>> values = new ArrayList<>();

        for (int i = 0; i < this.rowNumber; i++) {
            values.add(new ArrayList<>());
        }

        for (int col = 0; col < this.sheetColumns.size(); col++) {
            List<? extends Constable> columnValues = this.sheetColumns.get(col).getValues();

            for (int row = 0; row < this.rowNumber; row++) {
                values.get(row).add(columnValues.get(row));
            }
        }

        return Collections.unmodifiableList(values);
    }

    public boolean isSheetValid() {
        for (SheetColumn<? extends Constable> column : this.sheetColumns) {
            if (!column.isColumnValid()) {
                return false;
            }
        }
        return true;
    }

    // ************************************************************************
    //                          validation and helpers                         
    // ************************************************************************
    private void validateHeaderCount(String[] names) {
        if (names == null || names.length != this.sheetColumns.size()) {
            throw new IllegalArgumentException("Expected exactly " + this.sheetColumns.size() + " header names.");
        }
    }

    // ****************************************************************
    //                          internal class                         
    // ****************************************************************
    private class SheetHeaderCell {

        public final Label label;
        public final StackPane container;

        public SheetHeaderCell(Label label, StackPane container) {
            this.label = label;
            this.container = container;
        }

    }

}
