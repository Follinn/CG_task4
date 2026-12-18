package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.model.ModelEditor;
import com.cgvsu.objreader.*;

import org.junit.jupiter.api.Test;

class ModelEditorTest {
    final ObjFiles files = new ObjFiles(new ObjIO());

    @Test
    void deleteReindexes() {
        var m = files.read(ObjTest.V + "f 1 2 3\nf 2/1 3/1 4/1");
        assertEquals(1, ModelEditor.deleteFace(m, 1).faces().size());
        var n = ModelEditor.deleteVertex(m, 0);
        assertEquals(1, n.faces().size());
        assertEquals(2, n.faces().getFirst().getLast().vertex());
        assertEquals(0, n.faces().getFirst().getFirst().texture());
        assertEquals(4, m.vertices().size());
    }

    @Test
    void removeOrphans() {
        var m = files.read(ObjTest.V + "f 1 2 3\nf 2/1 3/1 4/1");
        var n = ModelEditor.compact(ModelEditor.deleteFace(m, 0));
        assertEquals(3, n.vertices().size());
        assertEquals(0, n.faces().getFirst().getFirst().vertex());
        assertEquals(0, n.faces().getFirst().getFirst().texture());
    }
}
