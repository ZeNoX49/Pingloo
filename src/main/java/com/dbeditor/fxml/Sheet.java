package com.dbeditor.fxml;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;

/**
 * Custom JavaFX sheet.
 */
public class Sheet extends ScrollPane {

    private final StringProperty headerStyle = new SimpleStringProperty();

    private final GridPane grid = new GridPane();

    private final List<SheetSpecialCell> headers = new ArrayList<>();
    private boolean hasHeader = false;
    private final StackPane spRowNumberHeader = new StackPane();
    private final List<SheetSpecialCell> subHeaders = new ArrayList<>();
    private boolean hasSubHeader = false;
    private final StackPane spRowNumberSubHeader = new StackPane();
    private final List<SheetSpecialCell> rowNumbers = new ArrayList<>();
    private boolean hasRowNumbers = false;
    private Integer selectedRow;

    private final List<SheetColumn<? extends Constable>> sheetColumns = new ArrayList<>();
    private int rowNumber = 0;

    // TODO: private final List<Double> widthPercent = new ArrayList<>();

    public Sheet(SheetColumn<? extends Constable>... sheetColumns) {
        this.sheetColumns.addAll(Arrays.asList(sheetColumns));

        for (SheetColumn<? extends Constable> columns : sheetColumns) {
            columns.setOnSelection((row) -> this.selectedRow = row);
        }

        super.setContent(this.grid);
        super.setHbarPolicy(ScrollBarPolicy.NEVER);
        super.setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
        super.setFocusTraversable(false);

        this.grid.prefWidthProperty().bind(super.widthProperty());
        this.grid.prefHeightProperty().bind(super.heightProperty());

        this.grid.setGridLinesVisible(true);

        super.vvalueProperty().addListener((a, b, c) -> this.updateHeaderPos());

        this.initializeHeaders();
        this.initializeColumns();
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

    private SheetSpecialCell createHeader(String text, boolean primary) {
        Label label = new Label(text);
        label.setPadding(new Insets(2));
        return new SheetSpecialCell(label, new StackPane(label), primary ? "-fx-font-weight: bold;" : "-fx-font-size: 11px;");
    }

    // *********************************************************
    //                          headers                         
    // *********************************************************
    public void setHeaders(String... names) {
        this.createHeaders(() -> this.hasHeader = true, this.headers, names, 1);
    }

    /**
     * si il n'y a pas de header, créer un header au lieu d'un subheader
     */
    public void setSubHeaders(String... names) {
        if (!this.hasHeader) {
            this.setHeaders(names);
            return;
        }

        this.createHeaders(() -> this.hasSubHeader = true, this.subHeaders, names, 2);
    }

    private void createHeaders(Runnable validateHeader, List<SheetSpecialCell> hList, String[] names, int firstRow) {
        if (names == null || names.length != this.sheetColumns.size()) {
            throw new IllegalArgumentException("Expected exactly " + this.sheetColumns.size() + " header names.");
        }
        validateHeader.run();

        int firstColumn = this.hasRowNumbers ? 1 : 0;

        if (this.hasRowNumbers) {
            for (int row = 0; row < this.rowNumber; row++) {
                StackPane container = this.rowNumbers.get(row).container;
                this.grid.getChildren().remove(container);
                this.grid.add(container, 0, firstRow + row);
            }
        }

        for (int col = 0; col < this.sheetColumns.size(); col++) {
            hList.get(col).label.setText(names[col] == null ? "" : names[col]);
            this.grid.add(hList.get(col).container, firstColumn + col, firstRow - 1);

            // on déplace les valeurs (si il y en a)
            SheetColumn<?> column = this.sheetColumns.get(col);
            for (int row = 0; row < this.rowNumber; row++) {
                StackPane container = column.getCellContainer(row);
                this.grid.getChildren().remove(container);
                this.grid.add(container, firstColumn + col, firstRow + row);
            }
        }
    }

    /**
     * Garde les headers visibles pendant le défilement.
     */
    private void updateHeaderPos() {
        Bounds vp = super.getViewportBounds();
        if (vp == null) {
            return;
        }

        double dy = Math.max(0, this.grid.getHeight() - vp.getHeight()) * super.getVvalue();

        if (this.hasHeader) {
            for (SheetSpecialCell h : this.headers) {
                h.container.setTranslateY(dy);
                h.container.toFront();
            }

            if (this.hasRowNumbers) {
                this.spRowNumberHeader.setTranslateY(dy);
                this.spRowNumberHeader.toFront();
            }

            if (this.hasSubHeader) {
                for (SheetSpecialCell h : this.subHeaders) {
                    h.container.setTranslateY(dy);
                    h.container.toFront();
                }

                if (this.hasRowNumbers) {
                    this.spRowNumberSubHeader.setTranslateY(dy);
                    this.spRowNumberSubHeader.toFront();
                }
            }
        }
    }

    // ******************************************************
    //                          rows                         
    // ******************************************************
    /**
     * ajoute la nouvelle {@code SheetSpecialCell} a {@code rowNumbers}
     */
    private StackPane createRowNumber(int row) {
        Label label = new Label(String.valueOf(row));
        label.setPadding(new Insets(3));
        StackPane container = new StackPane(label);
        this.rowNumbers.add(new SheetSpecialCell(label, container, ""));
        return container;
    }

    public void showRowNumber() {
        this.hasRowNumbers = true;

        int firstRow = this.hasHeader ? (this.hasSubHeader ? 2 : 1) : 0;
        int colSize = this.sheetColumns.size();

        // on déplacer les headers et subheaders de 1 vers la droite (si ils existent)
        if (this.hasHeader) {
            for (int col = 0; col < colSize; col++) {
                StackPane container = this.headers.get(col).container;
                this.grid.getChildren().remove(container);
                this.grid.add(container, 1 + col, 0);
            }

            this.spRowNumberHeader.setStyle(Sheet.this.headerStyle.get());
            this.headerStyle.addListener((a, b, newStyle) -> this.spRowNumberHeader.setStyle(newStyle));
            this.grid.add(this.spRowNumberHeader, 0, 0);

            if (this.hasSubHeader) {
                for (int col = 0; col < colSize; col++) {
                    StackPane container = this.subHeaders.get(col).container;
                    this.grid.getChildren().remove(container);
                    this.grid.add(container, 1 + col, 1);
                }

                this.spRowNumberSubHeader.setStyle(Sheet.this.headerStyle.get());
                this.headerStyle.addListener((a, b, newStyle) -> this.spRowNumberSubHeader.setStyle(newStyle));
                this.grid.add(this.spRowNumberSubHeader, 0, 1);
            }
        }

        // on déplace toutes les valeurs de 1 vers la droite
        for (int column = 0; column < colSize; column++) {
            SheetColumn<? extends Constable> sheetColumn = this.sheetColumns.get(column);
            for (int row = 0; row < this.rowNumber; row++) {
                StackPane container = sheetColumn.getCellContainer(row);
                this.grid.getChildren().remove(container);
                this.grid.add(container, 1 + column, firstRow + row);
            }
        }

        for (int row = 0; row < this.rowNumber; row++) {
            this.grid.add(this.createRowNumber(row), 0, firstRow + row);
        }
    }

    /**
     * Adds an empty row.
     */
    public void addRow() {
        this.addRow((column, col) -> column.addRow());
    }

    public void addRow(Constable... values) {
        if (values == null) {
            this.addRow();
            return;
        }

        if (values.length != this.sheetColumns.size()) {
            throw new IllegalArgumentException("Not the same number of values as this sheet.");
        }

        this.addRow((column, col) -> column.addRow(values[col]));
    }

    private void addRow(BiFunction<SheetColumn<?>, Integer, Runnable> runAddRow) {
        int firstColumn = this.hasRowNumbers ? 1 : 0;
        int firstRow = this.hasHeader ? (this.hasSubHeader ? 2 : 1) : 0;

        if (this.hasRowNumbers) {
            this.grid.add(this.createRowNumber(this.rowNumber + 1), 0, firstRow + this.rowNumber);
        }

        // récupère les listeners onAdd (ceux qui existent) pour les jouer une fois tous les ajouts de fait
        List<Runnable> onAddListeners = new ArrayList<>();

        for (int col = 0; col < this.sheetColumns.size(); col++) {
            SheetColumn<? extends Constable> column = this.sheetColumns.get(col);
            Runnable r = runAddRow.apply(column, col);
            this.grid.add(column.getCellContainer(this.rowNumber), firstColumn + col, firstRow + this.rowNumber);

            if (r != null) {
                onAddListeners.add(r);
            }
        }

        for (Runnable r : onAddListeners) {
            r.run();
        }

        this.rowNumber++;
    }

    public void removeRow(int row) {
        if (row < 0 || row >= this.rowNumber) {
            throw new IndexOutOfBoundsException("Invalid row index: " + row);
        }

        int firstColumn = this.hasRowNumbers ? 1 : 0;
        int firstRow = this.hasHeader ? (this.hasSubHeader ? 2 : 1) : 0;

        if (this.selectedRow != null) {
            if (this.selectedRow == row) {
                this.selectedRow = null;
            } else if (this.selectedRow > row) {
                this.selectedRow--;
            }
        }

        this.rowNumber--;

        if (this.hasRowNumbers) {
            // on enlève le dernier
            StackPane container = this.rowNumbers.remove(this.rowNumber).container;
            this.grid.getChildren().remove(container);
        }

        List<Runnable> remove = new ArrayList<>();

        for (int col = 0; col < this.sheetColumns.size(); col++) {
            SheetColumn<?> column = this.sheetColumns.get(col);

            // on enleve la cell
            StackPane container = column.getCellContainer(row);
            this.grid.getChildren().remove(container);
            remove.add(column.removeRow(row));

            // on descend toutes les autres cell
            for (int r = row; r < this.rowNumber; r++) {
                StackPane otherContainer = column.getCellContainer(r + 1); // +1 car la cell est supprimé plus tard
                this.grid.getChildren().remove(otherContainer);
                this.grid.add(otherContainer, firstColumn + col, firstRow + r);
            }
        }

        for (Runnable r : remove) {
            r.run();
        }

        this.updateHeaderPos();
    }

    /**
     * @return index de la ligne sélectionné
     */
    public Integer getSelectedRow() {
        return this.selectedRow;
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

    // *******************************************************
    //                          style                         
    // *******************************************************
    public String getGridStyle() {
        return this.grid.getStyle();
    }

    public void setGridStyle(String style) {
        this.grid.setStyle(style);
    }

    public String getHeaderStyle() {
        return this.headerStyle.get();
    }

    public void setHeaderStyle(String style) {
        this.headerStyle.set(style);
    }

    public String getCellStyle() {
        return SheetCell.STYLE_PROPERTY.get();
    }

    public void setCellStyle(String style) {
        SheetCell.STYLE_PROPERTY.set(style);
    }

    // ****************************************************************
    //                          internal class                         
    // ****************************************************************
    private class SheetSpecialCell {

        public final Label label;
        public final StackPane container;

        public SheetSpecialCell(Label label, StackPane container, String bonusStyle) {
            this.label = label;
            this.container = container;

            Consumer<String> updateStyle = (style) -> {
                label.setStyle(bonusStyle + style);
                container.setStyle(bonusStyle + style);
            };
            updateStyle.accept(Sheet.this.headerStyle.get());
            Sheet.this.headerStyle.addListener((a, b, newStyle) -> updateStyle.accept(newStyle));
        }

    }

}
