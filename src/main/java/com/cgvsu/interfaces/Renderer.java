package com.cgvsu.interfaces;

import com.cgvsu.model.Item;
import com.cgvsu.render_engine.Frame;
import com.cgvsu.render_engine.RenderOptions;

import java.util.List;

// render. Порядок объектов в списке задаёт их номера в кадре.
public interface Renderer {
    Frame render(
            List<Item> items,
            CameraController camera,
            int width,
            int height,
            RenderOptions options);
}
