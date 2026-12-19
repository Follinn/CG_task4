package com.cgvsu.objreader;

import com.cgvsu.interfaces.ModelIO;
import com.cgvsu.math.Mat4;
import com.cgvsu.model.Model;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;

public final class ObjFiles {
    private final ModelIO io;

    public ObjFiles(ModelIO io) {
        this.io = io;
    }

    public Model read(Path path) throws IOException {
        try (var in = Files.newBufferedReader(path)) {
            return io.read(in);
        } catch (MalformedInputException e) {
            // Геометрические записи OBJ используют ASCII. В старых файлах
            // комментарии и имена материалов могут быть в однобайтовой кодировке.
            try (var in = Files.newBufferedReader(path, StandardCharsets.ISO_8859_1)) {
                return io.read(in);
            }
        }
    }

    public Model read(String data) {
        try {
            return io.read(new BufferedReader(new StringReader(data)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void save(Path path, Model model, Mat4 matrix) throws IOException {
        // Полностью записываем новую модель перед заменой выбранного файла.
        Path tmp = Files.createTempFile(path.toAbsolutePath().getParent(), "vertex-", ".tmp");
        try {
            try (var out = Files.newBufferedWriter(tmp)) {
                io.write(out, model, matrix);
            }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
