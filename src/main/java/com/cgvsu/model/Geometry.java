package com.cgvsu.model;

import com.cgvsu.math.Vec3;
import com.cgvsu.model.Model.Corner;

import java.util.*;

public final class Geometry {
    public record Triangle(Corner a, Corner b, Corner c, int face) {}

    public final Model model;
    public final List<Triangle> triangles = new ArrayList<>();
    public final Vec3[] normals;
    private final Vec3[] faceNormals;
    private final List<List<Integer>> neighbors = new ArrayList<>();
    public final Vec3 center;
    public final double radius;

    public Geometry(Model model) {
        this.model = model;
        center = model.center();
        double maxDistance = 0;
        for (Vec3 point : model.vertices())
            maxDistance = Math.max(maxDistance, point.sub(center).length());
        radius = maxDistance;
        normals = new Vec3[model.vertices().size()];
        faceNormals = new Vec3[model.faces().size()];
        for (int i = 0; i < normals.length; i++) neighbors.add(new ArrayList<>());
        Arrays.fill(normals, Vec3.ZERO);
        for (int i = 0; i < model.faces().size(); i++) triangulate(model.faces().get(i), i);
        for (int i = 0; i < normals.length; i++) {
            normals[i] = normals[i].unit();
            // Когда все нормали отклоняются от средней не больше чем на 30°,
            // углы между ними не превышают 60°. Достаточно одной общей нормали.
            boolean smooth = true;
            for (int face : neighbors.get(i)) {
                if (normals[i].dot(faceNormals[face]) < Math.cos(Math.toRadians(30))) {
                    smooth = false;
                    break;
                }
            }
            if (smooth) neighbors.get(i).clear();
        }
    }

    public boolean isSmooth(int vertex) {
        return neighbors.get(vertex).isEmpty();
    }

    // На резком изгибе берём нормаль самой грани, иначе сглаживаем поверхность.
    public Vec3 normalAt(int vertex, int face) {
        if (isSmooth(vertex)) return normals[vertex];
        Vec3 current = faceNormals[face];
        Vec3 sum = Vec3.ZERO;
        for (int index : neighbors.get(vertex)) {
            Vec3 other = faceNormals[index];
            // Косинус 60 градусов равен 0.5. Более резкие углы не сглаживаем.
            if (current.dot(other) >= 0.5) sum = sum.add(other);
        }
        return sum.unit();
    }

    private Vec3 point(Corner c) {
        return model.vertices().get(c.vertex());
    }

    private Vec3 cross(Corner a, Corner b, Corner c) {
        return point(b).sub(point(a)).cross(point(c).sub(point(a)));
    }

    // Отсекаем уши в проекции на плоскость грани. Угол хранит оба индекса, в том числе на UV-швах.
    private void triangulate(List<Corner> face, int id) {
        Vec3 sum = Vec3.ZERO;
        for (int i = 1; i + 1 < face.size(); i++)
            sum = sum.add(cross(face.getFirst(), face.get(i), face.get(i + 1)));
        Vec3 n = sum.unit();
        faceNormals[id] = n;
        if (sum.length() == 0) return;
        for (Corner c : face) {
            int vertex = c.vertex();
            neighbors.get(vertex).add(id);
            normals[vertex] = normals[vertex].add(sum);
        }
        List<Corner> ring = new ArrayList<>(face);
        while (ring.size() > 3) {
            int size = ring.size();
            int remove = -1;
            for (int i = 0; i < size; i++) {
                Corner a = ring.get((i + size - 1) % size),
                        b = ring.get(i),
                        c = ring.get((i + 1) % size);
                double area = cross(a, b, c).dot(n);
                if (area == 0) {
                    remove = i;
                    continue;
                }
                if (area < 0) continue;
                boolean empty = true;
                for (Corner p : ring) {
                    if (p == a || p == b || p == c) continue;
                    if (cross(a, b, p).dot(n) >= 0
                            && cross(b, c, p).dot(n) >= 0
                            && cross(c, a, p).dot(n) >= 0) {
                        empty = false;
                        break;
                    }
                }
                if (empty) {
                    triangles.add(new Triangle(a, b, c, id));
                    remove = i;
                    break;
                }
            }
            if (remove < 0)
                throw new IllegalArgumentException("Проверьте контур грани № " + (id + 1));
            ring.remove(remove);
        }
        triangles.add(new Triangle(ring.get(0), ring.get(1), ring.get(2), id));
    }
}
