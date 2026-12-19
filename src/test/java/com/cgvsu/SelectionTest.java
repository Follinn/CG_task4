package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.objreader.*;
import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

class SelectionTest {
    final ObjFiles files = new ObjFiles(new ObjIO());
    private final Camera camera = new Camera("test");
    private final RenderEngine renderer = new RenderEngine();
    private Frame frame;
    private final Selection selection = new Selection();

    private Item cube() throws Exception {
        try (var in = getClass().getResourceAsStream("cube.obj")) {
            return new Item(
                    "Куб", files.read(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        }
    }

    private void draw(List<Item> items) {
        frame = renderer.render(items, camera, 600, 500, new RenderOptions(false, true, true));
        selection.paint(items, frame, camera);
    }

    @Test
    void faceAndVertexAreIndependent() throws Exception {
        var items = List.of(cube());
        draw(items);
        int pixel = 0;
        while (pixel < frame.faces.length && frame.faces[pixel] != 4) pixel++;
        assertTrue(pixel < frame.faces.length);
        selection.pick(items, frame, pixel % 600, pixel / 600);
        assertEquals(4, selection.index());
        assertEquals(1, selection.faceCount());
        selection.setVertices(true);
        assertNull(selection.item());
        assertEquals(-1, selection.index());
        draw(items);
        selection.pick(items, frame, 10, 10);
        assertNull(selection.item());
    }

    @Test
    void selectVisibleVertexAndUndo() throws Exception {
        Item cube = cube();
        var items = List.of(cube);
        selection.setVertices(true);
        draw(items);
        // Верхний правый угол передней стороны куба — вершина № 3.
        Vec3 point = camera.projection(1.2).point(camera.view().point(new Vec3(1, 1, 1)));
        int x = (int) ((1 + point.x()) * 300);
        int y = (int) ((1 - point.y()) * 250);
        selection.pick(items, frame, x + 2, y - 2);
        assertSame(cube, selection.item());
        assertEquals(2, selection.index());
        assertEquals(3, selection.faceCount());
        draw(items);
        assertEquals(0xffff9500, frame.pixels[y * 600 + x]);
        Model before = cube.model();
        cube.edit(ModelEditor.deleteVertex(before, selection.index()));
        selection.clear();
        assertEquals(7, cube.model().vertices().size());
        assertEquals(3, cube.model().faces().size());
        cube.undo();
        assertEquals(before, cube.model());
    }

    @Test
    void hiddenModelCannotBePicked() throws Exception {
        Item cube = cube();
        var items = List.of(cube);
        camera.yaw = 0;
        camera.pitch = 0;
        selection.setVertices(true);
        draw(items);
        int x = (int) (300 + 250 / (9 * Math.tan(Camera.FOV / 2)));
        selection.pick(items, frame, x, 550 - x);
        assertNotNull(selection.item());
        cube.visible = false;
        draw(items);
        selection.pick(items, frame, x, 550 - x);
        assertNull(selection.item());
    }
}
