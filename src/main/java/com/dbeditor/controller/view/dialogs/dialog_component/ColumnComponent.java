package com.dbeditor.controller.view.dialogs.dialog_component;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

import com.dbeditor.controller.CanvasController;
import com.dbeditor.fxml.Sheet;
import com.dbeditor.fxml.SheetColumn;
import com.dbeditor.fxml.SheetColumn.CellType;
import com.dbeditor.model.Column;
import com.dbeditor.model.Table;

import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ColumnComponent {

    // private static final ThemeManager T_M = Singleton.getInstance(ThemeManager.class);

    private static class Container {

        private final VBox vbox;

        public Container(Sheet sheet, Button add, Button delete) {
            HBox hbox = new HBox(add, delete);
            hbox.setSpacing(8);

            this.vbox = new VBox(sheet, hbox);
            this.vbox.setSpacing(15);
        }

        public VBox getContainer() {
            return this.vbox;
        }

    }

    private final boolean isEntity;
    private final Sheet sheet;
    private final Button addColumn;
    private final Button deleteColumn;
    private final Container container;

    private static Integer columnPK;   // static nécessaire pour le listener, pas gênant car une seule instance a chaque fois
    private final List<Column> columns = new ArrayList<>();
    private final Set<Column> columnsNew = new HashSet<>();
    private final Set<Column> columnsToDelete = new HashSet<>();

    public ColumnComponent(boolean isEntity) {
        this.isEntity = isEntity;
        this.sheet = ColumnComponent.createSheet(isEntity);

        this.addColumn = new Button("+ Ajouter ligne");
        this.deleteColumn = new Button("- Supprimer ligne");
        this.container = new Container(this.sheet, this.addColumn, this.deleteColumn);

        this.addColumn.setOnAction(e -> this.addColumn());
        this.deleteColumn.setOnAction(e -> this.removeSelectedColumn());

        // TODO: style
        this.sheet.setStyle(this.sheet.getStyle());
        this.addColumn.setStyle(this.addColumn.getStyle());
        this.deleteColumn.setStyle(this.deleteColumn.getStyle());
    }

    /**
     * Configure les colonnes de la TableView
     */
    private static Sheet createSheet(boolean isEntity) {
        SheetColumn<String> nameColumn = new SheetColumn<>(CellType.TEXT_CELL, String.class, "nouvelle_colonne", null);
        nameColumn.setNonNullColumn();
        nameColumn.setUniqueColumn();

        SheetColumn<String> typeColumn = new SheetColumn<>(CellType.TEXT_CELL, String.class, "VARACHAR(255)", null);
        typeColumn.setNonNullColumn();

        SheetColumn<Boolean> nnColumn = new SheetColumn<>(CellType.BOOLEAN_CELL, Boolean.class, false, null);
        SheetColumn<Boolean> uniqueColumn = new SheetColumn<>(CellType.BOOLEAN_CELL, Boolean.class, false, null);

        Sheet sheet;
        if (isEntity) {
            SheetColumn<Boolean> pkColumn = new SheetColumn<>(CellType.BOOLEAN_CELL, Boolean.class, false, null);
            SheetColumn<Boolean> aiColumn = new SheetColumn<>(CellType.BOOLEAN_CELL, Boolean.class, false, null);
            aiColumn.disableColumn(null, false);

            BiConsumer<Integer, Boolean> pkUpdater = (column, isPk) -> {
                if (isPk) {
                    ColumnComponent.columnPK = column;
                    pkColumn.disableColumn(column, false);
                    nnColumn.disableRow(column, true);
                    uniqueColumn.disableRow(column, true);
                    aiColumn.enableColumn(column);
                } else {
                    ColumnComponent.columnPK = null;
                    pkColumn.enableColumn();
                    nnColumn.enableColumn(column);
                    uniqueColumn.enableColumn(column);
                    aiColumn.disableRow(column, false);
                }
            };

            pkColumn.addListener((column, isPk) -> {
                if (ColumnComponent.columnPK == null || column == ColumnComponent.columnPK.intValue()) {
                    pkUpdater.accept(column, isPk);
                }
            });

            pkColumn.onAdd((column, isPk) -> {
                if (ColumnComponent.columnPK == null && isPk == true) {
                    pkUpdater.accept(column, true);
                }
            });

            pkColumn.onRemove((column, isPk) -> {
                if (ColumnComponent.columnPK == null) {
                    return;
                }

                if (column == ColumnComponent.columnPK.intValue()) {
                    pkUpdater.accept(column, false);
                } else if (column < ColumnComponent.columnPK) {
                    ColumnComponent.columnPK--;
                }
            });

            // TODO:
            typeColumn.setValidator(value -> {
                return true;
            });

            sheet = new Sheet(nameColumn, typeColumn, pkColumn, nnColumn, uniqueColumn, aiColumn);
            sheet.setHeaders("Name", "Type", "Primary Key", "Not Null", "Unique", "Auto Increment");
        } else {
            sheet = new Sheet(nameColumn, typeColumn, nnColumn, uniqueColumn);
            sheet.setHeaders("Name", "Type", "Not Null", "Unique");
        }

        sheet.setPrefSize(700, 250);
        return sheet;
    }

    public void addBaseColumns(List<Column> columns, boolean createKeyColumnIfEmpty) {
        if (columns.isEmpty()) {
            if (createKeyColumnIfEmpty) {
                // TODO: sql type -> new Int.getRepr(super.dbType)
                Column col = new Column("id", "INT");
                col.setPrimaryKey(true);
                this.addColumn(col, true);
            }
        } else {
            for (Column col : columns) {
                this.addColumn(col, false);
            }
        }
    }

    private void addColumn(Column column, boolean isNew) {
        this.sheet.addRow(
                column.name,
                column.type,
                column.isPrimaryKey(),
                column.isNotNull,
                column.isUnique,
                column.isAutoIncrementing
        );

        this.columns.add(column);

        if (isNew) {
            this.columnsNew.add(column);
        }
    }

    private void addColumn() {
        // TODO: sql type -> new VarcharSql(255).getRepr(super.dbType)
        this.addColumn(new Column("nouvelle_colonne", "VARCHAR(255)"), true);
    }

    private void removeSelectedColumn() {
        if (this.isEntity && this.columns.size() == 1) {
            CanvasController.showWarningAlert("Erreur", "Il faut au moins 1 colonnes");
            return;
        }

        Integer selected = this.sheet.getSelectedRow();
        if (selected == null) {
            CanvasController.showWarningAlert("Aucune sélection", "Veuillez sélectionner une colonne à supprimer.");
            return;
        }

        this.sheet.removeRow(selected);
        Column column = this.columns.remove(selected.intValue());
        if (!this.columnsNew.remove(column)) {
            this.columnsToDelete.add(column);
        }
    }

    public VBox getContainer() {
        return this.container.getContainer();
    }

    public boolean checkValidity(Function<List<Column>, Boolean> check) {
        if (!this.sheet.isSheetValid()) {
            CanvasController.showWarningAlert("Erreur", "Les valeurs ne sont pas toutes valides");
            return false;
        }

        Table temp = new Table("temp");
        this.buildColumns(temp);
        boolean valid = check.apply(temp.getColumns());

        if (valid) {
            // on le met a null pour que les prochaines utilisations ne soit pas impactées
            // possible de le faire ici car la page se ferme après
            ColumnComponent.columnPK = null;
        }

        return valid;
    }

    public void buildColumns(Table table) {
        List<List<? extends Constable>> values = this.sheet.getValues();

        for (int i = 0; i < values.size(); i++) {
            List<? extends Constable> row = values.get(i);
            Column column = this.columns.get(i);
            column.name = (String) row.get(0);
            column.type = (String) row.get(1);
            boolean primaryKey = Boolean.TRUE.equals(row.get(2));
            column.setPrimaryKey(primaryKey);
            column.isNotNull = primaryKey || Boolean.TRUE.equals(row.get(3));
            column.isUnique = primaryKey || Boolean.TRUE.equals(row.get(4));
            column.isAutoIncrementing = primaryKey && Boolean.TRUE.equals(row.get(5));
            if (this.columnsNew.contains(column)) {
                table.addAttribute(column);
            }
        }
        this.columnsToDelete.forEach(table::removeAttribute);
    }

}
