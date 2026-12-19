package com.cgvsu;

import com.cgvsu.interfaces.CameraController;
import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.render_engine.*;

import java.util.ArrayList;
import java.util.List;

// Выделение хранит и объект, и тип элемента. Индексы внутри программы начинаются с нуля.
final class Selection {
    private record Dot(Item item, int vertex, int x, int y, double distance) {}

    private final List<Dot> dots = new ArrayList<>();
    private boolean vertices;
    private Item item;
    private int index = -1;
    private boolean[] affected = new boolean[0];
    private int faceCount;

    void setVertices(boolean enabled) {
        clear();
        vertices = enabled;
        dots.clear();
    }

    boolean vertices() {
        return vertices;
    }

    Item item() {
        return item;
    }

    int index() {
        return index;
    }

    int faceCount() {
        return faceCount;
    }

    void clear() {
        item = null;
        index = -1;
        faceCount = 0;
        affected = new boolean[0];
    }

    void pick(List<Item> models, Frame frame, int x, int y) {
        clear();
        if (x < 0 || y < 0 || x >= frame.width || y >= frame.height) return;
        if (vertices) {
            // Рассматриваем только показанные на экране точки в пределах 9 пикселей.
            int best = 9 * 9;
            double distance = Double.MAX_VALUE;
            for (Dot dot : dots) {
                int dx = x - dot.x, dy = y - dot.y;
                int squared = dx * dx + dy * dy;
                if (squared < best || (squared == best && dot.distance < distance)) {
                    best = squared;
                    distance = dot.distance;
                    item = dot.item;
                    index = dot.vertex;
                }
            }
        } else {
            int pixel = y * frame.width + x;
            if (frame.objects[pixel] < 0) return;
            item = models.get(frame.objects[pixel]);
            index = frame.faces[pixel];
        }
        if (item == null) return;

        // До удаления показываем те же грани, которые уберёт ModelEditor.
        Model model = item.model();
        affected = new boolean[model.faces().size()];
        for (int i = 0; i < affected.length; i++) {
            affected[i] = vertices ? contains(model, i, index) : i == index;
            if (affected[i]) faceCount++;
        }
    }

    private boolean contains(Model model, int face, int vertex) {
        for (var corner : model.faces().get(face)) {
            if (corner.vertex() == vertex) return true;
        }
        return false;
    }

    void paint(List<Item> models, Frame frame, CameraController camera) {
        if (item != null) {
            int id = models.indexOf(item);
            for (int p = 0; p < frame.pixels.length; p++) {
                if (id >= 0 && frame.objects[p] == id && affected[frame.faces[p]]) {
                    // Оставляем часть исходного цвета, чтобы был виден рельеф.
                    int base = (frame.pixels[p] & 0x00fcfcfc) >> 2;
                    frame.pixels[p] = 0xffc06000 + base;
                }
            }
        }
        if (!vertices) return;
        dots.clear();
        Mat4 projection = camera.projection((double) frame.width / frame.height);
        Dot selected = null;
        for (int id = 0; id < models.size(); id++) {
            Item model = models.get(id);
            if (!model.visible) continue;
            Mat4 view = camera.view().mul(model.matrix());
            var points = model.model().vertices();
            int radius = points.size() > 1000 ? 2 : 4;
            for (int i = 0; i < points.size(); i++) {
                Vec3 point = view.point(points.get(i));
                if (-point.z() < camera.near() || -point.z() > camera.far()) continue;
                Vec3 ndc = projection.point(point);
                if (Math.abs(ndc.x()) > 1 || Math.abs(ndc.y()) > 1) continue;
                int x = (int) ((1 + ndc.x()) * frame.width / 2);
                int y = (int) ((1 - ndc.y()) * frame.height / 2);
                if (!visible(frame, id, model.model(), i, x, y)) continue;
                Dot dot = new Dot(model, i, x, y, -point.z());
                dots.add(dot);
                if (item == model && index == i) selected = dot;
                else drawDot(frame, dot, radius, 0xffeeeeee);
            }
        }
        if (selected != null) drawDot(frame, selected, 6, 0xffff9500);
    }

    // Вершина лежит на краю полигона. Рядом с ней должна быть видна хотя бы одна её грань.
    private boolean visible(Frame frame, int id, Model model, int vertex, int x, int y) {
        for (int row = Math.max(0, y - 1); row <= Math.min(y + 1, frame.height - 1); row++) {
            for (int col = Math.max(0, x - 1); col <= Math.min(x + 1, frame.width - 1); col++) {
                int p = row * frame.width + col;
                if (frame.objects[p] == id && contains(model, frame.faces[p], vertex)) return true;
            }
        }
        return false;
    }

    private void drawDot(Frame frame, Dot dot, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int x = dot.x + dx, y = dot.y + dy;
                if (x < 0 || x >= frame.width || y < 0 || y >= frame.height) continue;
                int r = dx * dx + dy * dy;
                if (r <= radius * radius) {
                    boolean border = r > (radius - 1) * (radius - 1);
                    frame.pixels[y * frame.width + x] = border ? 0xff272727 : color;
                }
            }
        }
    }
}
