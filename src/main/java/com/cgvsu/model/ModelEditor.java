package com.cgvsu.model;

import com.cgvsu.math.Vec3;
import com.cgvsu.model.Model.Corner;

import java.util.*;

public final class ModelEditor {
    private ModelEditor() {}

    public static Model compact(Model model) {
        int[] remap = new int[model.vertices().size()];
        Arrays.fill(remap, -1);
        for (var face : model.faces()) for (Corner c : face) remap[c.vertex()] = 0;
        List<Vec3> vertices = new ArrayList<>();
        for (int i = 0; i < remap.length; i++)
            if (remap[i] == 0) {
                remap[i] = vertices.size();
                vertices.add(model.vertices().get(i));
            }
        if (vertices.isEmpty())
            throw new IllegalArgumentException("Для очистки нужна хотя бы одна грань");
        List<List<Corner>> faces = new ArrayList<>();
        for (List<Corner> face : model.faces()) {
            List<Corner> newFace = new ArrayList<>();
            for (Corner corner : face) {
                newFace.add(new Corner(remap[corner.vertex()], corner.texture()));
            }
            faces.add(newFace);
        }
        return new Model(vertices, model.uv(), faces);
    }

    public static Model deleteFace(Model m, int index) {
        var next = new ArrayList<>(m.faces());
        next.remove(index);
        return new Model(m.vertices(), m.uv(), next);
    }

    public static Model deleteVertex(Model m, int index) {
        var points = new ArrayList<>(m.vertices());
        points.remove(index);
        // Удаляем инцидентные грани, сдвигаем только индексы геометрии.
        List<List<Corner>> next = new ArrayList<>();
        for (var face : m.faces()) {
            List<Corner> newFace = new ArrayList<>();
            boolean touchesVertex = false;
            for (Corner corner : face) {
                int v = corner.vertex();
                if (v == index) {
                    touchesVertex = true;
                    break;
                }
                if (v > index) v--;
                newFace.add(new Corner(v, corner.texture()));
            }
            if (!touchesVertex) next.add(newFace);
        }
        return new Model(points, m.uv(), next);
    }
}
