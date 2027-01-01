package com.dbeditor.fxml;

import java.lang.constant.Constable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

public abstract class SheetCell<T extends Constable> {

    protected static final StringProperty STYLE_PROPERTY = new SimpleStringProperty();   // débattable mais normalement le même style pour toutes les instances donc ca devrait le faire
    private static final String INVALID_STYLE = "-fx-border-color: #d9534f";

    protected final Class<T> type;
    private StackPane container;
    private boolean valid = true;

    private final Runnable onChange;
    private final Runnable runSelected;
    private final List<Consumer<T>> listeners = new ArrayList<>();
    private final List<Function<T, Boolean>> validators = new ArrayList<>();

    protected SheetCell(Class<T> type, Runnable onChange, Runnable runSelected) {
        this.type = type;
        this.onChange = onChange;
        this.runSelected = runSelected;
    }

    private void setContainer(Node editor, Pos alignment) {
        this.container = new StackPane(editor);
        this.container.setAlignment(alignment);
        this.container.setPadding(new Insets(1));

        this.updateStyle();
        SheetCell.STYLE_PROPERTY.addListener((a, b, c) -> this.updateStyle());
    }

    protected StackPane getContainer() {
        return this.container;
    }

    protected abstract T getValue();

    protected boolean isValid() {
        return this.valid;
    }

    /**
     * @param defaultValue {@code null} pour ne pas changer la valeur actuelle
     */
    protected abstract void setEnabled(boolean enabled, T defaultValue);

    protected void addListener(Consumer<T> listener) {
        this.listeners.add(listener);
    }

    protected void addValidator(Function<T, Boolean> validator) {
        this.validators.add(validator);
    }

    private void notifyAll(T value) {
        this.runSelected.run();
        this.onChange.run();

        for (Consumer<T> listener : this.listeners) {
            listener.accept(value);
        }

        this.runValidators(value);
    }

    private void runValidators(T value) {
        for (Function<T, Boolean> validator : this.validators) {
            if (!validator.apply(value)) {
                this.valid = false;
                this.updateStyle();
                return;
            }
        }

        this.valid = true;
        this.updateStyle();
    }

    protected void runValidators() {
        this.runValidators(this.getValue());
    }

    protected abstract void updateStyle();

    private static final Map<Class<?>, Function<String, ? extends Constable>> PARSERS = Map.of(
            String.class, String::valueOf,
            Byte.class, Byte::valueOf,
            Short.class, Short::valueOf,
            Integer.class, Integer::valueOf,
            Long.class, Long::valueOf,
            Float.class, Float::valueOf,
            Double.class, Double::valueOf
    );

    protected T parseValue(String value) {
        String val = value.trim();

        if (val.isEmpty()) {
            return null;
        }

        if (this.type == Character.class) {
            if (val.length() != 1) {
                throw new IllegalArgumentException("Exactly one character is required.");
            }
            return this.type.cast(val.charAt(0));
        }

        Function<String, ? extends Constable> parser = SheetCell.PARSERS.get(this.type);

        if (parser == null) {
            throw new IllegalArgumentException("Unsupported type: " + this.type.getSimpleName());
        }

        return this.type.cast(parser.apply(val));
    }

    // ******************************************************************
    //                          SheetBooleanCell                         
    // ******************************************************************
    protected static class SheetBooleanCell<Bool> extends SheetCell<Boolean> {

        private final CheckBox checkBox;

        protected SheetBooleanCell(boolean value, Runnable onChange, Runnable runSelected) {
            super(Boolean.class, onChange, runSelected);

            this.checkBox = new CheckBox();
            this.checkBox.setSelected(value);
            this.checkBox.setOnAction((e) -> super.notifyAll(this.checkBox.isSelected()));

            super.setContainer(this.checkBox, Pos.CENTER);
        }

        @Override
        protected Boolean getValue() {
            return this.checkBox.isSelected();
        }

        @Override
        protected void updateStyle() {
        }

        @Override
        protected void setEnabled(boolean enabled, Boolean defaultValue) {
            this.checkBox.setDisable(!enabled);
            if (defaultValue != null) {
                this.checkBox.setSelected(defaultValue);
            }
        }
    }

    // ***************************************************************
    //                          SheetTextCell                         
    // ***************************************************************
    protected static class SheetTextCell<T extends Constable> extends SheetCell<T> {

        private final TextField textField;

        protected SheetTextCell(Class<T> type, T value, Runnable onChange, Runnable runSelected) {
            super(type, onChange, runSelected);

            this.textField = new TextField();
            this.textField.setText(this.formatValue(value));

            this.textField.focusedProperty().addListener((observable, wasFocused, isFocused) -> {
                if (!isFocused) {
                    super.notifyAll(this.getValue());
                }
            });

            super.setContainer(this.textField, Pos.CENTER_LEFT);
        }

        private String formatValue(T value) {
            return value == null ? "NULL" : String.valueOf(value);
        }

        @Override
        protected T getValue() {
            return this.isNull() ? null : super.parseValue(this.textField.getText());
        }

        @Override
        protected void updateStyle() {
            this.textField.setStyle(SheetCell.STYLE_PROPERTY.get() + (super.valid ? "" : SheetCell.INVALID_STYLE));
        }

        @Override
        protected void setEnabled(boolean enabled, T defaultValue) {
            this.textField.setDisable(!enabled);
            if (defaultValue != null) {
                this.textField.setText(this.formatValue(defaultValue));
            }
        }

        protected boolean isNull() {
            return this.textField.getText().equals("NULL");
        }
    }

    // ********************************************************************
    //                          SheetSelectionCell                         
    // ********************************************************************
    protected static class SheetSelectionCell<T extends Constable> extends SheetCell<T> {

        private final ComboBox<String> comboBox;

        protected SheetSelectionCell(Class<T> type, T value, Runnable onChange, Runnable runSelected, String... values) {
            super(type, onChange, runSelected);

            this.comboBox = new ComboBox<>();
            this.comboBox.setItems(FXCollections.observableArrayList(values));
            this.comboBox.setValue(String.valueOf(value));

            this.comboBox.valueProperty().addListener((obs, oldValue, newValue) -> super.notifyAll(super.parseValue(newValue)));

            super.setContainer(this.comboBox, Pos.CENTER);
        }

        @Override
        protected T getValue() {
            return super.parseValue(this.comboBox.getValue());
        }

        @Override
        protected void updateStyle() {
            this.comboBox.setStyle(SheetCell.STYLE_PROPERTY.get() + (super.valid ? "" : SheetCell.INVALID_STYLE));
        }

        @Override
        protected void setEnabled(boolean enabled, T defaultValue) {
            this.comboBox.setDisable(!enabled);
            if (defaultValue != null) {
                this.comboBox.setValue(defaultValue.toString());
            }
        }
    }

}
