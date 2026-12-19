package com.cgvsu;

import com.cgvsu.math.*;
import com.cgvsu.model.*;

import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

// Правая панель меняет только модель, выбранную в списке.
class Inspector extends VBox {
    private final GuiController app;
    private final TextField[] position = new TextField[3];
    private final TextField[] rotation = new TextField[3];
    private final TextField[] scale = new TextField[3];
    private final ColorPicker color = new ColorPicker();
    private final Selection selection;
    private final Label selected = new Label();
    private final Button delete = new Button("Удалить выбранное");
    private final CheckBox compact = new CheckBox("Удалить свободные вершины");
    private final Label info = new Label();
    private final Label texture = new Label();
    private final Button undo = new Button("Отменить");

    Inspector(GuiController app) {
        this.app = app;
        selection = app.view.selection;
        setSpacing(5);

        Button apply = new Button("Применить");
        apply.setOnAction(e -> applyTransform());
        Button reset = new Button("Сбросить");
        reset.setOnAction(
                e -> {
                    app.active().transform = Transform.IDENTITY;
                    app.update();
                });
        getChildren()
                .addAll(
                        new Label("Положение"),
                        coordinates(position),
                        new Label("Поворот в градусах"),
                        coordinates(rotation),
                        new Label("Масштаб"),
                        coordinates(scale),
                        new HBox(8, apply, reset),
                        new Separator());

        color.setOnAction(e -> changeColor());
        Button load = new Button("Загрузить текстуру");
        load.setOnAction(e -> app.loadTexture());
        Button clear = new Button("Убрать");
        clear.setOnAction(
                e -> {
                    app.active().texture = null;
                    app.update();
                });
        texture.setMaxWidth(230);
        getChildren()
                .addAll(
                        new HBox(8, new Label("Цвет"), color),
                        new HBox(6, load, clear),
                        texture,
                        new Separator(),
                        info);

        ToggleGroup mode = new ToggleGroup();
        RadioButton polygons = new RadioButton("Полигоны");
        RadioButton vertices = new RadioButton("Вершины");
        polygons.setToggleGroup(mode);
        vertices.setToggleGroup(mode);
        polygons.setSelected(true);
        mode.selectedToggleProperty()
                .addListener(
                        (o, old, current) -> {
                            selection.setVertices(current == vertices);
                            showSelection();
                            app.view.draw();
                        });
        delete.setOnAction(e -> deleteSelected());
        undo.setOnAction(
                e -> {
                    selection.clear();
                    app.active().undo();
                    app.update();
                });
        undo.setTooltip(new Tooltip("Вернуть последнее удаление"));
        getChildren()
                .addAll(
                        new HBox(14, polygons, vertices),
                        selected,
                        compact,
                        new HBox(6, delete, undo));
    }

    void showSelection() {
        boolean empty = selection.item() == null;
        delete.setDisable(empty);
        if (empty) {
            selected.setText(selection.vertices() ? "Щёлкните по точке" : "Щёлкните по полигону");
        } else if (selection.vertices()) {
            selected.setText(
                    "Вершина № "
                            + (selection.index() + 1)
                            + "   •   Граней: "
                            + selection.faceCount());
        } else {
            selected.setText("Полигон № " + (selection.index() + 1));
        }
    }

    private HBox coordinates(TextField[] fields) {
        HBox row = new HBox(5);
        row.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 3; i++) {
            fields[i] = new TextField();
            fields[i].setPrefWidth(55);
            fields[i].setOnAction(e -> applyTransform());
            row.getChildren().addAll(new Label("" + "XYZ".charAt(i)), fields[i]);
        }
        return row;
    }

    private void write(TextField[] fields, Vec3 values) {
        for (int i = 0; i < 3; i++) fields[i].setText(Double.toString(values.axis(i)));
    }

    private Vec3 read(TextField[] fields) {
        double[] values = new double[3];
        for (int i = 0; i < 3; i++) {
            values[i] = Double.parseDouble(fields[i].getText().replace(',', '.'));
            if (Math.abs(values[i]) > 1e9) throw new NumberFormatException();
        }
        return new Vec3(values[0], values[1], values[2]);
    }

    void showModel(Item item) {
        showSelection();
        setDisable(item == null);
        if (item == null) {
            write(position, Vec3.ZERO);
            write(rotation, Vec3.ZERO);
            write(scale, Vec3.ONE);
            info.setText("Модель не выбрана");
            texture.setText("Нет текстуры");
            return;
        }
        write(position, item.transform.offset());
        write(rotation, item.transform.angles());
        write(scale, item.transform.scale());
        color.setValue(Color.web(String.format("#%06x", item.color)));
        texture.setText(item.texture == null ? "Нет текстуры" : item.texture.name());
        info.setText(
                "Вершин "
                        + item.model().vertices().size()
                        + "   Полигонов "
                        + item.model().faces().size());
        undo.setDisable(!item.canUndo());
    }

    private void applyTransform() {
        try {
            app.active().transform = new Transform(read(position), read(rotation), read(scale));
            app.view.draw();
        } catch (IllegalArgumentException ex) {
            app.error("Введите числа. Масштаб должен быть больше нуля.");
        }
    }

    private void changeColor() {
        Color c = color.getValue();
        int red = (int) Math.round(c.getRed() * 255);
        int green = (int) Math.round(c.getGreen() * 255);
        int blue = (int) Math.round(c.getBlue() * 255);
        app.active().color = (red << 16) | (green << 8) | blue;
        app.view.draw();
    }

    private void deleteSelected() {
        Item item = app.active();
        if (item == null || item != selection.item()) return;
        int index = selection.index();
        try {
            Model edited;
            if (selection.vertices()) {
                String question =
                        "Удалить вершину № "
                                + (index + 1)
                                + "? Вместе с ней удалятся все смежные грани ("
                                + selection.faceCount()
                                + ").";
                if (!app.confirm(question)) return;
                edited = ModelEditor.deleteVertex(item.model(), index);
            } else {
                edited = ModelEditor.deleteFace(item.model(), index);
            }
            if (compact.isSelected() && !edited.faces().isEmpty()) {
                edited = ModelEditor.compact(edited);
            }
            item.edit(edited);
            selection.clear();
            app.update();
        } catch (IllegalArgumentException ex) {
            app.error(ex.getMessage());
        }
    }
}
