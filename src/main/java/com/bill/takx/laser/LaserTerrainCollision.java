package com.bill.takx.laser;

import java.util.Objects;

/**
 * Traces a laser beam against sampled terrain elevations.
 *
 * The beam is represented as a straight line in ECEF coordinates.
 *
 * Terrain elevations are sampled at regular intervals along
 * the beam until an intersection is detected.
 *
 * The first detected intersection is refined using binary search.
 *
 * Sampling resolution is controlled by SAMPLE_STEP.
 */
public final class LaserTerrainCollision {

    /**
     * Distance in meters between terrain elevation samples.
     *
     * A 10-meter interval improves detection of narrow terrain
     * obstructions compared with the previous 50-meter interval.
     *
     * Smaller intervals increase terrain elevation queries.
     */
    private static final double SAMPLE_STEP = 10.0;
    /**
     * Number of binary-search iterations used to refine
     * the detected terrain intersection.
     */
    private static final int REFINE_STEPS = 12;

    private LaserTerrainCollision() {}

    @FunctionalInterface
    public interface TerrainElevation {
        double elevation(double latitude, double longitude);
    }

    public record Result(
            LaserCoordinateConverter.GeographicPoint endpoint,
            boolean blocked,
            double distanceMeters) {}

    /**
     * Traces a beam against terrain elevations.
     *
     * @param beam complete laser beam
     * @param terrain terrain elevation lookup function
     * @return collision endpoint, blocked state, and distance
     */
    public static Result trace(
            LaserBeamCalculator.Beam beam,
            TerrainElevation terrain) {

        Objects.requireNonNull(beam);
        Objects.requireNonNull(terrain);

        var start = LaserGeometry.geographicToECEF(
                beam.origin().latitude(),
                beam.origin().longitude(),
                beam.origin().altitude());

        var end = LaserGeometry.geographicToECEF(
                beam.endpoint().latitude(),
                beam.endpoint().longitude(),
                beam.endpoint().altitude());

        double dx = end.x() - start.x();
        double dy = end.y() - start.y();
        double dz = end.z() - start.z();

        double length = Math.sqrt(
                dx * dx + dy * dy + dz * dz);

        if (!Double.isFinite(length)) {
            throw new IllegalArgumentException(
                    "Invalid beam length");
        }

        if (length == 0.0) {
            return new Result(beam.origin(), false, 0.0);
        }

        double lastClear = 0.0;

        // Sample terrain along the beam at fixed intervals.
        for (double distance = SAMPLE_STEP;
             distance < length;
             distance += SAMPLE_STEP) {

            var point = pointAt(
                    start, dx, dy, dz,
                    distance / length);

            if (intersects(point, terrain)) {
                return refine(
                        start, dx, dy, dz,
                        length, lastClear,
                        distance, terrain);
            }

            lastClear = distance;
        }

        var endpoint = pointAt(
                start, dx, dy, dz, 1.0);

        if (intersects(endpoint, terrain)) {
            return refine(
                    start, dx, dy, dz,
                    length, lastClear,
                    length, terrain);
        }

        return new Result(
                beam.endpoint(), false, length);
    }

    private static Result refine(
            LaserGeometry.Point3D start,
            double dx,
            double dy,
            double dz,
            double length,
            double clear,
            double blocked,
            TerrainElevation terrain) {

        // Narrow the intersection interval using binary search.
        for (int i = 0; i < REFINE_STEPS; i++) {

            double middle = (clear + blocked) / 2.0;

            var point = pointAt(
                    start, dx, dy, dz,
                    middle / length);

            if (intersects(point, terrain)) {
                blocked = middle;
            } else {
                clear = middle;
            }
        }

        double hitDistance = (clear + blocked) / 2.0;

        var hit = pointAt(
                start, dx, dy, dz,
                hitDistance / length);

        return new Result(
                hit, true, hitDistance);
    }

    private static boolean intersects(
            LaserCoordinateConverter.GeographicPoint point,
            TerrainElevation terrain) {

        double elevation = terrain.elevation(
                point.latitude(),
                point.longitude());

        if (!Double.isFinite(elevation)) {
            throw new IllegalStateException(
                    "Terrain elevation unavailable");
        }

        // A collision occurs when the beam reaches terrain height.
        return point.altitude() <= elevation;
    }

    private static LaserCoordinateConverter.GeographicPoint pointAt(
            LaserGeometry.Point3D start,
            double dx,
            double dy,
            double dz,
            double fraction) {

        var ecef = new LaserGeometry.Point3D(
                start.x() + dx * fraction,
                start.y() + dy * fraction,
                start.z() + dz * fraction);

        return LaserCoordinateConverter.toGeographic(ecef);
    }
}
