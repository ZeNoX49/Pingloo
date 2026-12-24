package com.dbeditor.fxml;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import com.dbeditor.fxml.SheetCell.SheetBooleanCell;
import com.dbeditor.fxml.SheetCell.SheetSelectionCell;
import com.dbeditor.fxml.SheetCell.SheetTextCell;

import javafx.scene.layout.StackPane;

/**
 * Supported type: {@code Boolean}, {@code Character}, {@code String},
 * {@code Byte}, {@code Short}, {@code Integer}, {@code Long}, {@code Float},
 * {@code Double}
 */
public class SheetColumn<T extends Constable> {

    public static enum CellType {
        BOOLEAN_CELL, TEXT_CELL, SELECTION_CELL;
    }

    private final CellType cellType;
    protected final Class<T> columnType;
    private final T defaultValue;

    private final List<SheetCell<T>> rows = new ArrayList<>();
    private final List<String> selectionValue;
    private Consumer<Integer> onSelection;
    private boolean isNonNull = false;
    private boolean isUnique = false;
    private final List<BiConsumer<Integer, T>> rowsListeners = new ArrayList<>();
    private BiConsumer<Integer, T> onAddListener;
    private BiConsumer<Integer, T> onRemoveListener;
    private Function<T, Boolean> rowsValidator;
    private boolean isEnabled = true;
    private T disabledValue;

    public SheetColumn(CellType cellType, Class<T> columnType, T defaultValue, List<String> selectionValue) {
        this.cellType = cellType;
        this.columnType = columnType;
        this.defaultValue = defaultValue;
        this.selectionValue = cellType == CellType.SELECTION_CELL ? selectionValue : null;
    }

    protected void setOnSelection(Consumer<Integer> onSelection) {
        this.onSelection = onSelection;
    }

    public void setNonNullColumn() {
        if (this.cellType == CellType.BOOLEAN_CELL) {
            throw new IllegalArgumentException("not null: impossible for boolean column");
        }

        this.isNonNull = true;

        for (SheetCell<T> cell : this.rows) {
            this.addNonNullValidator(cell);
        }
    }

    private void addNonNullValidator(SheetCell<T> cell) {
        if (cell instanceof SheetTextCell textCell) {
            textCell.addValidator(value -> !textCell.isNull());
        } else if (cell instanceof SheetSelectionCell selectionCell) {
            selectionCell.addValidator(value -> !this.selectionValue.contains(String.valueOf(value)) && !String.valueOf(value).equals("NULL"));
        }
    }

    public void setUniqueColumn() {
        // TODO: a voir, est peut-etre possible pour des selections en fonction de la construction d'une table
        if (this.cellType != CellType.TEXT_CELL) {
            throw new IllegalArgumentException("unique: only possible for text column");
        }

        this.isUnique = true;

        for (int i = 0; i < this.rows.size(); i++) {
            if (this.rows.get(i) instanceof SheetTextCell<T> textCell) {
                this.addUniqueValidator(textCell);
            } else {
                throw new Error("An error as occured");
            }
        }
    }

    private void addUniqueValidator(SheetTextCell<T> textCell) {
        textCell.addValidator(newValue -> {
            for (SheetCell<T> cell : this.rows) {
                if (cell == textCell) {
                    continue;
                }

                if (cell instanceof SheetTextCell<T> otherCell) {
                    if (newValue.equals(otherCell.getValue())) {
                        return false;
                    }
                } else {
                    throw new Error("An error as occured");
                }
            }
            return true;
        });
    }

    public void addListener(BiConsumer<Integer, T> listener) {
        this.rowsListeners.add(listener);

        for (SheetCell<T> cell : this.rows) {
            cell.addListener((newValue) -> listener.accept(this.rows.indexOf(cell), newValue));
        }
    }

    public void onAdd(BiConsumer<Integer, T> onAddListener) {
        this.onAddListener = onAddListener;
    }

    public void onRemove(BiConsumer<Integer, T> onRemoveListener) {
        this.onRemoveListener = onRemoveListener;
    }

    public void setValidator(Function<T, Boolean> validator) {
        this.rowsValidator = validator;

        for (SheetCell<T> cell : this.rows) {
            cell.addValidator(validator);
        }
    }

    public void enableColumn() {
        this.isEnabled = true;

        for (SheetCell<T> cell : this.rows) {
            cell.setEnabled(true, null);
        }
    }

    /**
     * @param exceptRow {@code null} pour pour désactiver toutes la colonne
     * @param disabledValue {@code null} pour ne pas changer la valeur actuelle
     */
    public void disableColumn(Integer exceptRow, T disabledValue) {
        if (exceptRow != null) {
            this.checkRowIndex(exceptRow);
        }

        this.isEnabled = false;
        this.disabledValue = disabledValue;

        for (int i = 0; i < this.rows.size(); i++) {
            if (exceptRow != null && i == exceptRow) {
                continue;
            }

            this.rows.get(i).setEnabled(false, disabledValue);
        }
    }

    public void enableColumn(int row) {
        this.checkRowIndex(row);
        this.rows.get(row).setEnabled(true, null);
    }

    /**
     * @param disabledValue {@code null} pour ne pas changer la valeur actuelle
     */
    public void disableRow(int row, T disabledValue) {
        this.checkRowIndex(row);
        this.rows.get(row).setEnabled(false, disabledValue);
    }

    /**
     * @return le runnable pour le listener {@code onAdd}, {@code null} si il y
     * n'existe pas
     */
    protected Runnable addRow() {
        return this.addRow(this.defaultValue);
    }

    /**
     * @return le runnable pour le listener {@code onAdd}, {@code null} si il y
     * n'existe pas
     */
    protected Runnable addRow(Constable v) {
        int rowNumber = this.rows.size();

        T value = this.normalizeValue(v);
        SheetCell<T> cell = this.createCell(value);
        this.rows.add(cell);

        if (this.isNonNull) {
            this.addNonNullValidator(cell);
        }

        if (this.isUnique) {
            if (cell instanceof SheetTextCell<T> textCell) {
                this.addUniqueValidator(textCell);
            } else {
                throw new Error("An error as occured");
            }
        }

        for (BiConsumer<Integer, T> listener : this.rowsListeners) {
            cell.addListener((newValue) -> listener.accept(this.rows.indexOf(cell), newValue));
        }

        if (this.rowsValidator != null) {
            cell.addValidator(this.rowsValidator);
        }

        if (!this.isEnabled) {
            cell.setEnabled(false, this.disabledValue);
        }

        for (SheetCell<T> c : this.rows) {
            c.runValidators();
        }

        return this.onAddListener != null ? () -> this.onAddListener.accept(rowNumber, value) : null;
    }

    /**
     * fais fonctionner {@code onRemoveListener} si il existe et renvoie le
     * runnable de la suppression
     */
    protected Runnable removeRow(int row) {
        if (this.onRemoveListener != null) {
            SheetCell<T> cell = this.rows.get(row);
            this.onRemoveListener.accept(row, cell.getValue());
        }

        return () -> {
            this.rows.remove(row);

            for (SheetCell<T> c : this.rows) {
                c.runValidators();
            }
        };
    }

    private T normalizeValue(Constable value) {
        if (value == null) {
            return null;
        }

        if (!this.columnType.isInstance(value)) {
            throw new IllegalArgumentException("Expected " + this.columnType.getSimpleName() + " but received " + value.getClass().getSimpleName());
        }

        return this.columnType.cast(value);
    }

    private SheetCell<T> createCell(T value) {
        Runnable onChange = () -> {
            for (SheetCell<T> cell : this.rows) {
                cell.runValidators();
            }
        };

        AtomicReference<SheetCell<T>> cellReference = new AtomicReference<>();

        Runnable runSelected = () -> {
            SheetCell<T> cell = cellReference.get();

            int index = this.rows.indexOf(cell);

            if (index >= 0 && this.onSelection != null) {
                this.onSelection.accept(index);
            }
        };

        SheetCell<T> cell = switch (this.cellType) {
            case BOOLEAN_CELL ->
                new SheetBooleanCell(Boolean.TRUE.equals(value), onChange, runSelected);
            case TEXT_CELL ->
                new SheetTextCell<>(this.columnType, value, onChange, runSelected);
            case SELECTION_CELL ->
                new SheetSelectionCell<>(this.columnType, value, onChange, runSelected, this.selectionValue.toArray(String[]::new));
            default ->
                null;
        };

        cellReference.set(cell);

        return cell;
    }

    private void checkRowIndex(int row) {
        if (row < 0 || row >= this.rows.size()) {
            throw new IndexOutOfBoundsException("Invalid row index: " + row);
        }
    }

    protected boolean isColumnValid() {
        for (SheetCell<T> cell : this.rows) {
            if (!cell.isValid()) {
                return false;
            }
        }
        return true;
    }

    protected StackPane getCellContainer(int index) {
        return this.rows.get(index).getContainer();
    }

    protected List<T> getValues() {
        List<T> values = new ArrayList<>();

        for (SheetCell<T> cell : this.rows) {
            values.add(cell.getValue());
        }

        return Collections.unmodifiableList(values);
    }

}
