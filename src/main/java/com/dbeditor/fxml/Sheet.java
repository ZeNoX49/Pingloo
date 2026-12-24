package com.dbeditor.fxml;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;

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
    private final List<Label> rowNumbers = new ArrayList<>();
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
        this.createHeader(() -> this.hasHeader = true, this.headers, names, 1);
    }

    /**
     * si il n'y a pas de header, créer un header au lieu d'un subheader
     */
    public void setSubHeaders(String... names) {
        if (!this.hasHeader) {
            this.setHeaders(names);
            return;
        }

        this.createHeader(() -> this.hasSubHeader = true, this.subHeaders, names, 2);
    }

    private void createHeader(Runnable validateHeader, List<SheetHeaderCell> hList, String[] names, int firstRow) {
        if (names == null || names.length != this.sheetColumns.size()) {
            throw new IllegalArgumentException("Expected exactly " + this.sheetColumns.size() + " header names.");
        }
        validateHeader.run();

        int firstColumn = this.hasRowNumbers ? 1 : 0;

        if (this.hasRowNumbers) {
            for (int row = 0; row < this.rowNumber; row++) {
                Label label = this.rowNumbers.get(row);
                this.grid.getChildren().remove(label);
                this.grid.add(label, 0, firstRow + row);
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
        this.hasRowNumbers = true;

        int firstRow = this.hasHeader ? (this.hasSubHeader ? 2 : 1) : 0;

        // on déplace toutes les valeurs de 1 vers la droite
        for (int column = 0; column < this.sheetColumns.size(); column++) {
            SheetColumn<? extends Constable> sheetColumn = this.sheetColumns.get(column);
            for (int row = 0; row < this.rowNumber; row++) {
                StackPane container = sheetColumn.getCellContainer(row);
                // TODO: set size (width percent)
                this.grid.add(container, 1 + column, firstRow + row);
            }
        }

        for (int row = 0; row < this.rowNumber; row++) {
            Label label = new Label(String.valueOf(row));
            this.rowNumbers.add(label);
            this.grid.add(label, 0, firstRow + row);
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
            Label label = new Label(String.valueOf(this.rowNumber + 1));
            this.rowNumbers.add(label);
            this.grid.add(label, 0, firstRow + this.rowNumber);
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
            Label label = this.rowNumbers.remove(this.rowNumber);
            this.grid.getChildren().remove(label);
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
