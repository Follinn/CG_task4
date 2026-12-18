package com.cgvsu.model;

import com.cgvsu.math.Mat4;
import com.cgvsu.math.Transform;
import com.cgvsu.math.Vec3;

// Один объект на сцене. Одна и та же модель может использоваться несколько раз.
public final class Item {
    public record Texture(int width, int height, int[] pixels, String name) {}

    public final String name;
    public final Vec3 pivot;
    public Transform transform = Transform.IDENTITY;
    public int color = 0xbfbfbf;
    public boolean visible = true;
    public Texture texture;
    private Model model;
    private final java.util.ArrayDeque<Model> history = new java.util.ArrayDeque<>();

    public boolean canUndo() {
        return !history.isEmpty();
    }

    public void edit(Model next) {
        history.push(model);
        if (history.size() > 20) history.removeLast();
        model = next;
    }

    public void undo() {
        if (canUndo()) model = history.pop();
    }

    public Item(String name, Model model) {
        this.name = name;
        this.model = model;
        pivot = model.center();
    }

    public Model model() {
        return model;
    }

    public Mat4 matrix() {
        return transform.matrix(pivot);
    }

    @Override
    public String toString() {
        return name;
    }
}
