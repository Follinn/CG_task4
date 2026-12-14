package com.cgvsu;

import com.cgvsu.interfaces.*;
import com.cgvsu.model.Item;
import com.cgvsu.objreader.ObjIO;
import com.cgvsu.render_engine.*;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.image.PixelFormat;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

// Тестовое окно для проверки трёх частей проекта на одной модели.
public class Simple3DViewer extends Application {
    private final ModelIO files = new ObjIO();
    private final CameraController camera = new Camera("Камера 1");
    private final Renderer renderer = new RenderEngine();
    private final RenderOptions options = new RenderOptions(true, false, false);
    private final Canvas canvas = new Canvas();
    private List<Item> models;
    private double mouseX, mouseY;

    private Item loadCube() throws IOException {
        InputStream input = getClass().getResourceAsStream("cube.obj");
        if (input == null) throw new IOException("Не найден cube.obj");
        try (var reader =
                new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return new Item("Куб", files.read(reader));
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        Item cube = loadCube();
        models = List.of(cube);
        camera.frame(cube.pivot, Math.sqrt(3), 1);

        StackPane view = new StackPane(canvas);
        canvas.setManaged(false);
        canvas.widthProperty().bind(view.widthProperty());
        canvas.heightProperty().bind(view.heightProperty());
        canvas.widthProperty().addListener(e -> draw());
        canvas.heightProperty().addListener(e -> draw());
        view.setStyle("-fx-background-color: #363636;");
        setupMouse();

        Label help = new Label("ЛКМ — вращение       ПКМ — сдвиг       Колесо — масштаб");
        BorderPane root = new BorderPane(view);
        root.setBottom(help);
        help.setStyle("-fx-padding: 8 12;");
        stage.setTitle("Vertex • cube.obj");
        stage.setScene(new Scene(root, 800, 600));
        stage.setMinWidth(480);
        stage.setMinHeight(340);
        stage.show();
        draw();
    }

    private void setupMouse() {
        canvas.setOnMousePressed(
                e -> {
                    mouseX = e.getX();
                    mouseY = e.getY();
                });
        canvas.setOnMouseDragged(
                e -> {
                    double dx = e.getX() - mouseX;
                    double dy = e.getY() - mouseY;
                    if (e.getButton() == MouseButton.PRIMARY) camera.orbit(dx, dy);
                    if (e.getButton() == MouseButton.SECONDARY)
                        camera.pan(dx, dy, canvas.getHeight());
                    mouseX = e.getX();
                    mouseY = e.getY();
                    draw();
                });
        canvas.setOnScroll(
                e -> {
                    camera.zoom(e.getDeltaY() / 40);
                    draw();
                });
    }

    private void draw() {
        int w = (int) canvas.getWidth();
        int h = (int) canvas.getHeight();
        if (w == 0 || h == 0) return;
        Frame frame = renderer.render(models, camera, w, h, options);
        var graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, w, h);
        graphics.getPixelWriter()
                .setPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), frame.pixels, 0, w);
    }
}
