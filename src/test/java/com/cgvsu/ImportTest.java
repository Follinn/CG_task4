package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.objreader.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.Charset;
import java.nio.file.*;

class ImportTest {
    final ObjFiles files = new ObjFiles(new ObjIO());

    @Test
    void forwardIndices() {
        assertEquals(1, files.read("f 1/1 2/1 3/1\n" + ObjTest.V).faces().size());
    }

    @Test
    void legacyNames(@TempDir Path temp) throws Exception {
        Path path = temp.resolve("Русский.obj");
        Files.writeString(
                path,
                "mtllib Денис.mtl\n" + ObjTest.V + "f 1 2 3",
                Charset.forName("windows-1251"));
        assertEquals(4, files.read(path).vertices().size());
    }
}
