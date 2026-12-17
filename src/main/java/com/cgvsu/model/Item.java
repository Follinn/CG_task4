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
    private final Model model;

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
