package com.cgvsu.render_engine;

import static java.lang.Math.*;

import com.cgvsu.interfaces.*;
import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.model.Model.*;

import java.util.*;

public final class RenderEngine implements Renderer {
    private boolean light, texture, wire;
    private Frame frame;
    private final Map<Item, Geometry> meshes = new WeakHashMap<>();
    private int width, height;
    private double[] depth;
    private Mat4 projection;

    private record Vertex(Vec3 pos, Vec3 normal, double u, double v) {
        Vertex mix(Vertex b, double t) {
            return new Vertex(
                    pos.mul(1 - t).add(b.pos.mul(t)),
                    normal.mul(1 - t).add(b.normal.mul(t)),
                    u + (b.u - u) * t,
                    v + (b.v - v) * t);
        }
    }

    private record Screen(double x, double y, double invZ, Vertex attr) {}

    private record Surface(int id, int face, int color, Item.Texture map) {}

    @Override
    public Frame render(
            List<Item> items, CameraController camera, int w, int h, RenderOptions options) {
        light = options.light();
        wire = options.wire();
        texture = options.texture();
        if (frame == null || width != w || height != h) {
            frame = new Frame(w, h);
            width = w;
            height = h;
            depth = new double[w * h];
        } else {
            Arrays.fill(frame.pixels, 0);
            Arrays.fill(frame.objects, -1);
            Arrays.fill(frame.faces, -1);
            Arrays.fill(depth, 0);
        }
        projection = camera.projection((double) w / h);
        Mat4 view = camera.view();
        for (int id = 0; id < items.size(); id++) {
            Item item = items.get(id);
            if (!item.visible) continue;
            drawModel(item, id, camera, view);
        }
        return frame;
    }

    private void drawModel(Item item, int id, CameraController camera, Mat4 view) {
        // Модель неизменяема. Повторно готовим геометрию только после правки.
        Geometry mesh = meshes.get(item);
        if (mesh == null || mesh.model != item.model()) {
            mesh = new Geometry(item.model());
            meshes.put(item, mesh);
        }
        Mat4 mv = view.mul(item.matrix());
        Mat4 normalMatrix = view.mul(item.transform.normals());
        // Соседние треугольники обычно используют одни и те же вершины.
        // Переводим их в экранные координаты всего один раз за кадр.
        Screen[] cache = new Screen[mesh.normals.length];
        for (var tri : mesh.triangles) {
            Screen a = vertex(tri.a(), tri.face(), mesh, mv, normalMatrix, cache);
            Screen b = vertex(tri.b(), tri.face(), mesh, mv, normalMatrix, cache);
            Screen c = vertex(tri.c(), tri.face(), mesh, mv, normalMatrix, cache);
            boolean uv = tri.a().texture() >= 0 && tri.b().texture() >= 0 && tri.c().texture() >= 0;
            Surface surface =
                    new Surface(id, tri.face(), item.color, texture && uv ? item.texture : null);
            drawTriangle(a, b, c, surface, camera);
        }
    }

    private Screen vertex(
            Corner c, int face, Geometry mesh, Mat4 mv, Mat4 normalMatrix, Screen[] cache) {
        int index = c.vertex();
        UV uv = c.texture() < 0 ? null : mesh.model.uv().get(c.texture());
        double u = uv == null ? 0 : uv.u();
        double v = uv == null ? 0 : uv.v();
        // На шве текстуры координаты могут отличаться. На ребре куба отличаются нормали.
        Screen ready = cache[index];
        if (ready != null && ready.attr.u == u && ready.attr.v == v) return ready;

        Vec3 position = mv.point(mesh.model.vertices().get(index));
        Vec3 normal = light ? normalMatrix.direction(mesh.normalAt(index, face)).unit() : Vec3.ZERO;
        Screen result = project(new Vertex(position, normal, u, v));
        if (mesh.isSmooth(index)) cache[index] = result;
        return result;
    }

    private void drawTriangle(Screen a, Screen b, Screen c, Surface s, CameraController camera) {
        double front = -max(a.attr.pos.z(), max(b.attr.pos.z(), c.attr.pos.z()));
        double back = -min(a.attr.pos.z(), min(b.attr.pos.z(), c.attr.pos.z()));
        if (back < camera.near() || front > camera.far()) return;
        if (front >= camera.near() && back <= camera.far()) {
            raster(a, b, c, s);
        } else {
            // Отсекаем пересечения с границами камеры в 3D и проецируем новые точки.
            List<Vertex> polygon = clip(List.of(a.attr, b.attr, c.attr), camera.near(), true);
            polygon = clip(polygon, camera.far(), false);
            for (int j = 1; j + 1 < polygon.size(); j++)
                raster(
                        project(polygon.getFirst()),
                        project(polygon.get(j)),
                        project(polygon.get(j + 1)),
                        s);
        }
    }

    private List<Vertex> clip(List<Vertex> in, double plane, boolean near) {
        if (in.isEmpty()) return in;
        var out = new ArrayList<Vertex>();
        Vertex prev = in.getLast();
        for (Vertex v : in) {
            double a = -prev.pos.z() - plane, b = -v.pos.z() - plane;
            if ((a < 0 && b > 0) || (a > 0 && b < 0)) out.add(prev.mix(v, a / (a - b)));
            if (near ? b >= 0 : b <= 0) out.add(v);
            prev = v;
        }
        return out;
    }

    private Screen project(Vertex v) {
        // Точки позади камеры нужны только для отсечения.
        if (v.pos.z() >= 0) return new Screen(0, 0, 0, v);
        Vec3 ndc = projection.point(v.pos);
        return new Screen(
                (ndc.x() + 1) * width * .5, (1 - ndc.y()) * height * .5, -1 / v.pos.z(), v);
    }

    // Перебираем пиксели внутри прямоугольника, который охватывает треугольник.
    private void raster(Screen a, Screen b, Screen c, Surface surface) {
        int left = max(0, (int) floor(min(a.x, min(b.x, c.x))));
        int right = min(width - 1, (int) max(a.x, max(b.x, c.x)));
        int top = max(0, (int) floor(min(a.y, min(b.y, c.y))));
        int bottom = min(height - 1, (int) max(a.y, max(b.y, c.y)));

        double area = (b.y - c.y) * (a.x - c.x) + (c.x - b.x) * (a.y - c.y);
        if (abs(area) < 1e-10) return;

        if (left > right || top > bottom) return;
        double borderA = 0, borderB = 0, borderC = 0;
        if (wire) {
            borderA = .6 * hypot(b.x - c.x, b.y - c.y) / abs(area);
            borderB = .6 * hypot(a.x - c.x, a.y - c.y) / abs(area);
            borderC = .6 * hypot(a.x - b.x, a.y - b.y) / abs(area);
        }

        // В пределах строки при переходе к следующему пикселю веса меняются на константу.
        double stepA = (b.y - c.y) / area;
        double stepB = (c.y - a.y) / area;
        double dx = left + .5 - c.x;
        for (int y = top; y <= bottom; y++) {
            double dy = y + .5 - c.y;
            double alpha = ((b.y - c.y) * dx + (c.x - b.x) * dy) / area;
            double beta = ((c.y - a.y) * dx + (a.x - c.x) * dy) / area;
            for (int x = left; x <= right; x++, alpha += stepA, beta += stepB) {
                double gamma = 1 - alpha - beta;
                if (alpha < -1e-8 || beta < -1e-8 || gamma < -1e-8) continue;

                // Храним обратную глубину. Чем она больше, тем ближе поверхность.
                int index = y * width + x;
                double inverseZ = alpha * a.invZ + beta * b.invZ + gamma * c.invZ;
                if (inverseZ <= depth[index]) continue;
                depth[index] = inverseZ;
                frame.objects[index] = surface.id;
                frame.faces[index] = surface.face;

                // Для перспективы учитываем, что вершины на разном расстоянии.
                int rgb = surface.color;
                if (wire && (alpha < borderA || beta < borderB || gamma < borderC)) {
                    rgb = 0x10212e;
                } else if (light || surface.map != null) {
                    double z = 1 / inverseZ;
                    double weightA = alpha * a.invZ * z;
                    double weightB = beta * b.invZ * z;
                    double weightC = gamma * c.invZ * z;
                    rgb = pixelColor(surface, a.attr, b.attr, c.attr, weightA, weightB, weightC);
                }
                frame.pixels[index] = 0xff000000 | rgb;
            }
        }
    }

    private int sample(Item.Texture map, double u, double v) {
        double x = u < 0 || u > 1 ? u - Math.floor(u) : u;
        double y = v < 0 || v > 1 ? v - Math.floor(v) : v;
        return map.pixels()[
                Math.min(map.height() - 1, (int) ((1 - y) * map.height())) * map.width()
                        + Math.min(map.width() - 1, (int) (x * map.width()))];
    }

    private int pixelColor(
            Surface surface, Vertex a, Vertex b, Vertex c, double i, double j, double k) {
        int rgb = surface.color;
        if (surface.map != null) {
            double u = i * a.u + j * b.u + k * c.u;
            double v = i * a.v + j * b.v + k * c.v;
            rgb = sample(surface.map, u, v);
        }
        if (!light) return rgb;

        double x = i * a.normal.x() + j * b.normal.x() + k * c.normal.x();
        double y = i * a.normal.y() + j * b.normal.y() + k * c.normal.y();
        double z = i * a.normal.z() + j * b.normal.z() + k * c.normal.z();
        Vec3 normal = new Vec3(x, y, z).unit();
        return shade(rgb, normal);
    }

    // Свет в координатах камеры: основной сверху слева и слабый справа.
    private static final Vec3 MAIN = new Vec3(-0.55, 0.85, 0.65).unit();
    private static final Vec3 FILL = new Vec3(1, 0.25, 0.25).unit();
    private static final Vec3 HIGHLIGHT = MAIN.add(new Vec3(0, 0, 1)).unit();

    private static int shade(int rgb, Vec3 normal) {
        double main = max(0, normal.dot(MAIN));
        double fill = max(0, normal.dot(FILL));
        double brightness = 0.32 + 0.72 * main + 0.19 * fill;
        // Широкий блик на матовой поверхности и слабая подсветка края.
        // Для степени 16 достаточно четырёх возведений в квадрат.
        double highlight = max(0, normal.dot(HIGHLIGHT));
        for (int i = 0; i < 4; i++) highlight *= highlight;
        double rim = 1 - min(1, abs(normal.z()));
        double edge = rim * rim * rim;
        int shine = (int) (34 * highlight + 26 * edge);
        int red = min(255, (int) (((rgb >> 16) & 255) * brightness) + shine);
        int green = min(255, (int) (((rgb >> 8) & 255) * brightness) + shine);
        int blue = min(255, (int) ((rgb & 255) * brightness) + shine);
        return (red << 16) | (green << 8) | blue;
    }
}
