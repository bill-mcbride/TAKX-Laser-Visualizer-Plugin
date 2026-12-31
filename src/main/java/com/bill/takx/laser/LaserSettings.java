package com.bill.takx.laser;

import java.awt.Color;
import java.util.Objects;

public record LaserSettings(
        double azimuth,
        double elevation,
        double range,
        double originHeight,
        Color color,
        boolean terrainCollision,
        boolean visible) {

    public LaserSettings {
        if (!Double.isFinite(azimuth)
                || azimuth < 0 || azimuth > 360)
            throw new IllegalArgumentException("Azimuth must be 0 to 360");

        if (!Double.isFinite(elevation)
                || elevation < -90 || elevation > 90)
            throw new IllegalArgumentException("Elevation must be -90 to 90");

        if (!Double.isFinite(range)
                || range < 0 || range > 20000)
            throw new IllegalArgumentException("Range must be 0 to 20000 meters");

        if (!Double.isFinite(originHeight))
            throw new IllegalArgumentException("Invalid origin height");

        Objects.requireNonNull(color, "Color is required");
    }

    public static LaserSettings defaults() {
        return new LaserSettings(
                0.0,
                0.0,
                5000.0,
                1.5,
                Color.GREEN,
                false,
                true
        );
    }
}