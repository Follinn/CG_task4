package com.cgvsu.render_engine;

import java.util.Arrays;

// Для точки (x, y) индекс во всех трёх массивах равен y * width + x.
// pixels хранит цвет ARGB, objects и faces — индексы объекта и исходного полигона.
public final class Frame {
    public final int width, height;
    public final int[] pixels, objects, faces;

    public Frame(int width, int height) {
        if (width <= 0 || height <= 0) throw new IllegalArgumentException("Неверный размер кадра");
        this.width = width;
        this.height = height;
        pixels = new int[width * height];
        objects = new int[width * height];
        faces = new int[width * height];
        Arrays.fill(objects, -1);
        Arrays.fill(faces, -1);
    }
}
