package com.cgvsu.interfaces;

import com.cgvsu.math.Mat4;
import com.cgvsu.model.Model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;

// gui. Вызывающий код открывает и закрывает файл.
public interface ModelIO {
    Model read(BufferedReader input) throws IOException;

    // Для сохранения без преобразований передаём Mat4.identity().
    void write(Writer output, Model model, Mat4 matrix) throws IOException;
}
