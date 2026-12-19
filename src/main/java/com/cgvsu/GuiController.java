package com.cgvsu;

import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.objreader.*;
import com.cgvsu.render_engine.*;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.*;

import java.io.*;
import java.nio.file.*;

class GuiController {
    private final Stage stage;
    private final ComboBox<Item> models = new ComboBox<>();
    private final CameraManager manager = new CameraManager();
    private final ComboBox<Camera> cameras = new ComboBox<>();
    private final CheckBox wire = new CheckBox("Сетка");
    private final CheckBox light = new CheckBox("Свет");
    private final CheckBox texture = new CheckBox("Текстура");
    private final CheckBox visible = new CheckBox("Показывать модель");
    private final CheckBox transform = new CheckBox("Сохранять с преобразованиями");
    private final Button save = new Button("Сохранить OBJ");
    private final Button remove = new Button("Убрать");
    private final ObjFiles files = new ObjFiles(new ObjIO());
    private int cubeNumber = 0;
    final Viewport view = new Viewport(models.getItems());
    final Inspector inspector = new Inspector(this);

    GuiController(Stage stage) {
        this.stage = stage;
    }

    BorderPane createWindow() {
        BorderPane window = new BorderPane();
        window.setTop(createToolbar());
        window.setCenter(view);
        view.setStyle("-fx-background-color: linear-gradient(to bottom, #393939, #505050);");
        view.setOnMouseClicked(
                e -> {
                    if (!e.isStillSincePress() || e.getButton() != MouseButton.PRIMARY) return;
                    view.finishMotion();
                    Selection selection = view.selection;
                    selection.pick(models.getItems(), view.frame, (int) e.getX(), (int) e.getY());
                    if (selection.item() != null && selection.item() != active())
                        models.setValue(selection.item());
                    inspector.showSelection();
                    view.draw();
                });
        window.addEventFilter(
                KeyEvent.KEY_PRESSED,
                e -> {
                    if (e.getCode() == KeyCode.ESCAPE && view.selection.item() != null) {
                        view.selection.clear();
                        inspector.showSelection();
                        view.draw();
                        e.consume();
                    }
                });

        VBox settings =
                new VBox(
                        7,
                        createModelPanel(),
                        new Separator(),
                        createCameraPanel(),
                        new Separator(),
                        inspector);
        settings.setPadding(new Insets(10));
        ScrollPane scroll = new ScrollPane(settings);
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(314);
        window.setRight(scroll);
        Label help =
                new Label(
                        "ЛКМ — выбор и вращение      ПКМ — сдвиг      Колесо — масштаб      Esc —"
                                + " снять выделение");
        help.setPadding(new Insets(8));
        window.setBottom(help);
        update();
        return window;
    }

    private ToolBar createToolbar() {
        Button open = new Button("Открыть OBJ");
        open.setOnAction(e -> openFile());
        Button cube = new Button("Добавить куб");
        cube.setOnAction(e -> addCube());
        save.setOnAction(e -> saveFile());
        Button fit = new Button("Показать всё");
        fit.setOnAction(e -> view.showAll());
        light.setSelected(true);
        texture.setSelected(true);
        light.setOnAction(e -> changeMode());
        texture.setOnAction(e -> changeMode());
        wire.setOnAction(e -> changeMode());
        return new ToolBar(open, save, cube, fit, new Separator(), wire, texture, light);
    }

    private VBox createModelPanel() {
        models.setPrefWidth(175);
        models.setOnAction(
                e -> {
                    if (view.selection.item() != null && view.selection.item() != active()) {
                        view.selection.clear();
                        view.draw();
                    }
                    updateControls();
                });
        remove.setOnAction(
                e -> {
                    if (confirm("Убрать выбранную модель со сцены?")) {
                        models.getItems().remove(active());
                        models.getSelectionModel().selectFirst();
                        update();
                    }
                });
        visible.setOnAction(
                e -> {
                    active().visible = visible.isSelected();
                    view.selection.clear();
                    inspector.showSelection();
                    view.draw();
                });
        return new VBox(6, new Label("Модель"), new HBox(6, models, remove), visible, transform);
    }

    private HBox createCameraPanel() {
        cameras.setPrefWidth(110);
        refreshCameras();
        cameras.setOnAction(
                e -> {
                    Camera selected = cameras.getValue();
                    if (selected == null || selected == manager.active()) return;
                    manager.select(selected);
                    view.camera = manager.active();
                    view.draw();
                });
        Button add = new Button("Новая");
        add.setOnAction(
                e -> {
                    manager.add();
                    refreshCameras();
                });
        Button delete = new Button("Удалить");
        delete.setOnAction(
                e -> {
                    if (manager.removeActive()) refreshCameras();
                    else error("В сцене должна остаться хотя бы одна камера.");
                });
        return new HBox(5, cameras, add, delete);
    }

    private void refreshCameras() {
        cameras.setValue(null);
        cameras.getItems().setAll(manager.cameras());
        cameras.setValue(manager.active());
        view.camera = manager.active();
        view.draw();
    }

    private void changeMode() {
        view.options =
                new RenderOptions(wire.isSelected(), texture.isSelected(), light.isSelected());
        view.draw();
    }

    Item active() {
        return models.getValue();
    }

    void update() {
        updateControls();
        view.draw();
    }

    private void updateControls() {
        Item item = active();
        save.setDisable(item == null);
        remove.setDisable(item == null);
        visible.setDisable(item == null);
        visible.setSelected(item != null && item.visible);
        inspector.showModel(item);
    }

    private void addModel(Item item) {
        if (new Geometry(item.model()).triangles.isEmpty()) {
            error("В модели нет граней с ненулевой площадью.");
            return;
        }
        models.getItems().add(item);
        models.setValue(item);
        updateControls();
        view.showAll();
    }

    private void addCube() {
        try (InputStream input = getClass().getResourceAsStream("cube.obj")) {
            Model model =
                    files.read(
                            new String(
                                    input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            cubeNumber++;
            Item cube = new Item("Куб " + cubeNumber, model);
            Vec3 offset = new Vec3(models.getItems().size() * 3, 0, 0);
            cube.transform = new Transform(offset, Vec3.ZERO, Vec3.ONE);
            addModel(cube);
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    private FileChooser objChooser() {
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("Wavefront OBJ", "*.obj", "*.OBJ"));
        return chooser;
    }

    private void openFile() {
        File file = objChooser().showOpenDialog(stage);
        if (file != null) loadFile(file);
    }

    void loadFile(File file) {
        try {
            Model model = files.read(file.toPath());
            addModel(new Item(file.getName(), model));
        } catch (IOException | IllegalArgumentException e) {
            error(file.getName() + "\n" + e.getMessage());
        }
    }

    private void saveFile() {
        FileChooser chooser = objChooser();
        chooser.setInitialFileName("model.obj");
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        if (!file.getName().toLowerCase().endsWith(".obj")) {
            file = new File(file.getPath() + ".obj");
            if (file.exists() && !confirm("Заменить файл " + file.getName() + "?")) return;
        }
        Mat4 matrix = Mat4.identity();
        if (transform.isSelected()) matrix = active().matrix();
        try {
            files.save(file.toPath(), active().model(), matrix);
        } catch (IOException | IllegalArgumentException e) {
            error(e.getMessage());
        }
    }

    void loadTexture() {
        if (!active().model().hasTextureCoordinates()) {
            error("Для текстуры нужны координаты vt в OBJ.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.getExtensionFilters()
                .add(
                        new FileChooser.ExtensionFilter(
                                "Изображение",
                                "*.jpg",
                                "*.png",
                                "*.jpeg",
                                "*.JPG",
                                "*.PNG",
                                "*.JPEG"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        try (InputStream input = Files.newInputStream(file.toPath())) {
            Image image = new Image(input);
            if (image.isError() || image.getPixelReader() == null)
                throw new IOException("Не удалось прочитать изображение.");
            int width = (int) image.getWidth();
            int height = (int) image.getHeight();
            int[] pixels = new int[width * height];
            image.getPixelReader()
                    .getPixels(
                            0,
                            0,
                            width,
                            height,
                            PixelFormat.getIntArgbInstance(),
                            pixels,
                            0,
                            width);
            active().texture = new Item.Texture(width, height, pixels, file.getName());
            texture.setSelected(true);
            changeMode();
            update();
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    boolean confirm(String message) {
        Alert dialog =
                new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        dialog.initOwner(stage);
        dialog.setHeaderText(null);
        return dialog.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    void error(String message) {
        Alert dialog = new Alert(Alert.AlertType.ERROR, message);
        dialog.initOwner(stage);
        dialog.setTitle("Ошибка");
        dialog.setHeaderText(null);
        dialog.showAndWait();
    }
}
