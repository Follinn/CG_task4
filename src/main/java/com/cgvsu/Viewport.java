package com.cgvsu;

import com.cgvsu.interfaces.*;
import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.render_engine.*;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.List;

// Область рисунка. Здесь переводим действия мыши в движения камеры.
class Viewport extends StackPane {
    final Selection selection = new Selection();
    private final Renderer renderer = new RenderEngine();
    Frame frame;
    RenderOptions options = new RenderOptions(false, true, true);
    CameraController camera = new Camera("Камера 1");
    private final Canvas canvas = new Canvas();
    private final List<Item> models;
    private double mouseX, mouseY;

    // Мышь может прислать несколько движений между двумя кадрами JavaFX.
    // Камеру двигаем сразу, но рисуем только её последнее положение.
    private boolean moved;
    private boolean previewVisible;
    private long lastMove;
    private long frameTime;
    private final Renderer previewRenderer = new RenderEngine();
    private WritableImage smallImage;

    private final AnimationTimer timer =
            new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (moved) {
                        moved = false;
                        lastMove = now;
                        drawMotion();
                    } else if (now - lastMove >= 120_000_000L) {
                        stop();
                        if (previewVisible) draw();
                    }
                }
            };

    private void requestMotion() {
        moved = true;
        timer.start();
    }

    Viewport(List<Item> models) {
        this.models = models;
        setMinSize(100, 100);
        setFocusTraversable(true);
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener(e -> requestMotion());
        canvas.heightProperty().addListener(e -> requestMotion());

        canvas.setOnMousePressed(
                e -> {
                    requestFocus();
                    mouseX = e.getX();
                    mouseY = e.getY();
                });
        canvas.setOnMouseDragged(
                e -> {
                    double dx = e.getX() - mouseX;
                    double dy = e.getY() - mouseY;
                    if (e.getButton() == MouseButton.PRIMARY) {
                        camera.orbit(dx, dy);
                    } else {
                        camera.pan(dx, dy, getHeight());
                    }
                    mouseX = e.getX();
                    mouseY = e.getY();
                    requestMotion();
                });
        canvas.setOnScroll(
                e -> {
                    camera.zoom(e.getDeltaY() / 40);
                    requestMotion();
                });
        setOnKeyPressed(
                e -> {
                    switch (e.getCode()) {
                        case LEFT -> camera.orbit(-10, 0);
                        case RIGHT -> camera.orbit(10, 0);
                        case UP -> camera.orbit(0, 10);
                        case DOWN -> camera.orbit(0, -10);
                        case W -> camera.zoom(1);
                        case S -> camera.zoom(-1);
                        case F -> {
                            showAll();
                            e.consume();
                            return;
                        }
                        default -> {
                            return;
                        }
                    }
                    e.consume();
                    requestMotion();
                });
    }

    // Сначала находим центр сцены, потом расстояние до самой дальней вершины.
    void showAll() {
        Vec3 center = Vec3.ZERO;
        int count = 0;
        for (Item item : models) {
            if (item.visible) {
                center = center.add(item.matrix().point(item.model().center()));
                count++;
            }
        }
        if (count == 0) {
            draw();
            return;
        }
        center = center.mul(1.0 / count);
        double radius = 0;
        for (Item item : models) {
            if (!item.visible) continue;
            Mat4 matrix = item.matrix();
            for (Vec3 point : item.model().vertices()) {
                double distance = matrix.point(point).sub(center).length();
                radius = Math.max(radius, distance);
            }
        }
        camera.frame(center, radius, getWidth() / Math.max(1, getHeight()));
        draw();
    }

    // Если полный кадр занимал больше 18 мс, во время движения ограничиваем
    // число пикселей. После остановки всегда показываем исходное разрешение.
    private void drawMotion() {
        int width = (int) canvas.getWidth();
        int height = (int) canvas.getHeight();
        if (width < 1 || height < 1) return;
        int limit = 400_000;
        if (frameTime <= 18_000_000L || width * height <= limit || models.isEmpty()) {
            drawFull();
            return;
        }

        double scale = Math.sqrt((double) limit / (width * height));
        int w = Math.max(1, (int) Math.round(width * scale));
        int h = Math.max(1, (int) Math.round(height * scale));
        if (smallImage == null || w != smallImage.getWidth() || h != smallImage.getHeight()) {
            smallImage = new WritableImage(w, h);
        }
        Frame preview = previewRenderer.render(models, camera, w, h, options);
        selection.paint(models, preview, camera);
        smallImage
                .getPixelWriter()
                .setPixels(0, 0, w, h, PixelFormat.getIntArgbPreInstance(), preview.pixels, 0, w);
        var graphics = canvas.getGraphicsContext2D();
        graphics.clearRect(0, 0, width, height);
        graphics.drawImage(smallImage, 0, 0, width, height);
        previewVisible = true;
    }

    // Для выбора грани нужны точные номера пикселей, даже сразу после поворота.
    void finishMotion() {
        if (moved || previewVisible) draw();
    }

    void draw() {
        timer.stop();
        moved = false;
        drawFull();
    }

    private void drawFull() {
        previewVisible = false;
        long start = System.nanoTime();
        int width = (int) canvas.getWidth();
        int height = (int) canvas.getHeight();
        if (width < 1 || height < 1) return;
        frame = renderer.render(models, camera, width, height, options);
        selection.paint(models, frame, camera);
        var graphics = canvas.getGraphicsContext2D();
        graphics.getPixelWriter()
                .setPixels(
                        0,
                        0,
                        width,
                        height,
                        PixelFormat.getIntArgbPreInstance(),
                        frame.pixels,
                        0,
                        width);
        frameTime = System.nanoTime() - start;
        if (models.isEmpty()) {
            graphics.setFill(Color.web("#dedede"));
            graphics.fillText(
                    "Откройте OBJ-файл или добавьте куб", width / 2.0 - 120, height / 2.0);
        }
    }
}
