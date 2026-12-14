package com.cgvsu.model;

import com.cgvsu.math.Vec3;

import java.util.*;

public record Model(List<Vec3> vertices, List<UV> uv, List<List<Corner>> faces) {
    public record UV(double u, double v) {}

    public record Corner(int vertex, int texture) {}

    public Model {
        vertices = List.copyOf(vertices);
        uv = List.copyOf(uv);
        List<List<Corner>> copy = new ArrayList<>();
        for (List<Corner> face : faces) copy.add(List.copyOf(face));
        faces = List.copyOf(copy);
        if (vertices.isEmpty()) throw new IllegalArgumentException("Нет вершин в модели");
    }

    public boolean hasTextureCoordinates() {
        for (List<Corner> face : faces) {
            boolean complete = true;
            for (Corner c : face) {
                if (c.texture() < 0) complete = false;
            }
            if (complete) return true;
        }
        return false;
    }

    public Vec3 center() {
        double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (Vec3 v : vertices)
            for (int i = 0; i < 3; i++) {
                min[i] = Math.min(min[i], v.axis(i));
                max[i] = Math.max(max[i], v.axis(i));
            }
        return new Vec3(min[0] + max[0], min[1] + max[1], min[2] + max[2]).mul(.5);
    }
}
