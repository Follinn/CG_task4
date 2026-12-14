package com.cgvsu.interfaces;

import com.cgvsu.math.Mat4;
import com.cgvsu.math.Vec3;

// math. GUI передаёт движение мыши в пикселях, рендер получает матрицы.
public interface CameraController {
    void orbit(double dx, double dy);

    void pan(double dx, double dy, double height);

    void zoom(double steps);

    void frame(Vec3 center, double radius, double aspect);

    Mat4 view();

    Mat4 projection(double aspect);

    double near();

    double far();
}
