package com.cgvsu.render_engine;

import com.cgvsu.interfaces.CameraController;
import com.cgvsu.interfaces.Renderer;
import com.cgvsu.math.*;
import com.cgvsu.model.Item;

import java.util.List;

// Для первой проверки рисуем только рёбра. Режимы отрисовки добавит ветка render.
public class RenderEngine implements Renderer {
    @Override
    public Frame render(
            List<Item> items, CameraController camera, int w, int h, RenderOptions options) {
        Frame frame = new Frame(w, h);
        Mat4 projection = camera.projection((double) w / h);
        for (int id = 0; id < items.size(); id++) {
            Item item = items.get(id);
            if (!item.visible) continue;
            Mat4 view = camera.view().mul(item.matrix());
            Vec3[] points = new Vec3[item.model().vertices().size()];
            for (int i = 0; i < points.length; i++) {
                Vec3 p = view.point(item.model().vertices().get(i));
                if (p.z() < -camera.near()) points[i] = projection.point(p);
            }
            for (int f = 0; f < item.model().faces().size(); f++) {
                var face = item.model().faces().get(f);
                for (int j = 0; j < face.size(); j++) {
                    Vec3 a = points[face.get(j).vertex()];
                    Vec3 b = points[face.get((j + 1) % face.size()).vertex()];
                    if (a != null && b != null) line(frame, a, b, id, f, item.color);
                }
            }
        }
        return frame;
    }

    private void line(Frame frame, Vec3 a, Vec3 b, int id, int face, int color) {
        int width = frame.width, height = frame.height;
        double x = (1 + a.x()) * width / 2;
        double y = (1 - a.y()) * height / 2;
        double dx = (b.x() - a.x()) * width / 2;
        double dy = (a.y() - b.y()) * height / 2;
        int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
        steps = Math.clamp(steps, 1, 2 * (width + height));
        for (int i = 0; i <= steps; i++) {
            int col = (int) (x + dx * i / steps);
            int row = (int) (y + dy * i / steps);
            if (col < 0 || col >= width || row < 0 || row >= height) continue;
            int pixel = row * width + col;
            frame.pixels[pixel] = 0xff000000 | color;
            frame.objects[pixel] = id;
            frame.faces[pixel] = face;
        }
    }
}
