package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.interfaces.*;
import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.objreader.*;
import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

class IntegrationTest {
    @Test
    void deletedFaceDisappearsAndUndoRestoresIt() {
        var files = new ObjFiles(new ObjIO());
        Item item = new Item("Квадрат", files.read(ObjTest.V + "f 1 2 3 4"));
        List<Item> scene = List.of(item);
        Renderer renderer = new RenderEngine();
        CameraController camera = new CameraManager().active();
        camera.frame(item.pivot, 1, 1);
        RenderOptions settings = new RenderOptions(false, false, true);
        Frame frame = renderer.render(scene, camera, 200, 200, settings);
        int[] original = frame.pixels.clone();
        int face = frame.faces[100 * 200 + 100];
        assertEquals(0, face);
        item.edit(ModelEditor.deleteFace(item.model(), face));
        frame = renderer.render(scene, camera, 200, 200, settings);
        assertTrue(Arrays.stream(frame.objects).allMatch(id -> id == -1));
        item.undo();
        frame = renderer.render(scene, camera, 200, 200, settings);
        assertArrayEquals(original, frame.pixels);
    }
}
