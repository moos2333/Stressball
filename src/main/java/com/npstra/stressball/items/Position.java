package com.npstra.stressball.items;

final class Position {
    double x;
    double y;
    double z;

    Position(double x, double y, double z) {
        set(x, y, z);
    }

    void set(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
