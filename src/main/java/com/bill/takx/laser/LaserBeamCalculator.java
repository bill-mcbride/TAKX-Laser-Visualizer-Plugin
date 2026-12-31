package com.bill.takx.laser;

import java.util.Objects;

/**
 * Calculates laser beam origin and endpoint coordinates.
 *
 * Combines terrain elevation, origin height, azimuth,
 * elevation angle, and slant range.
 *
 * All altitudes and distances are expressed in meters.
 */
public final class LaserBeamCalculator {

    private LaserBeamCalculator() {}

    public record Beam(
            LaserCoordinateConverter.GeographicPoint origin,
            LaserCoordinateConverter.GeographicPoint endpoint) {}

    /**
     * Calculates the full beam without terrain clipping.
     *
     * @param latitude origin latitude in degrees
     * @param longitude origin longitude in degrees
     * @param terrainAltitude terrain elevation in meters
     * @param settings user-selected laser parameters
     * @return geographic beam origin and endpoint
     */
    public static Beam calculate(
            double latitude,
            double longitude,
            double terrainAltitude,
            LaserSettings settings) {

        Objects.requireNonNull(settings, "Settings required");

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180
                || !Double.isFinite(terrainAltitude)) {
            throw new IllegalArgumentException("Invalid origin coordinates");
        }

        // Convert height above terrain to absolute altitude.
        double originAltitude =
                terrainAltitude + settings.originHeight();

        var origin = new LaserCoordinateConverter.GeographicPoint(
                latitude,
                longitude,
                originAltitude
        );

        // Calculate endpoint in Earth-centered coordinates.
        var ecefEndpoint = LaserGeometry.calculateEndpoint(
                latitude,
                longitude,
                originAltitude,
                settings.azimuth(),
                settings.elevation(),
                settings.range()
        );

        // Convert endpoint back to geographic coordinates.
        var endpoint =
                LaserCoordinateConverter.toGeographic(ecefEndpoint);

        return new Beam(origin, endpoint);
    }

    public static void main(String[] args) {

        LaserSettings settings = LaserSettings.defaults();

        Beam result = calculate(
                40.0,
                -111.0,
                1500.0,
                settings
        );

        System.out.println("3D LASER TEST");
        System.out.println("--------------");

        System.out.printf("Origin latitude: %.6f%n",
                result.origin().latitude());

        System.out.printf("Origin longitude: %.6f%n",
                result.origin().longitude());

        System.out.printf("Origin altitude: %.3f m%n",
                result.origin().altitude());

        System.out.printf("Endpoint latitude: %.6f%n",
                result.endpoint().latitude());

        System.out.printf("Endpoint longitude: %.6f%n",
                result.endpoint().longitude());

        System.out.printf("Endpoint altitude: %.3f m%n",
                result.endpoint().altitude());

        var a = LaserGeometry.geographicToECEF(
                result.origin().latitude(),
                result.origin().longitude(),
                result.origin().altitude()
        );

        var b = LaserGeometry.geographicToECEF(
                result.endpoint().latitude(),
                result.endpoint().longitude(),
                result.endpoint().altitude()
        );

        double distance = Math.sqrt(
                Math.pow(b.x() - a.x(), 2)
                + Math.pow(b.y() - a.y(), 2)
                + Math.pow(b.z() - a.z(), 2)
        );

        System.out.printf("Beam length: %.3f meters%n", distance);

        if (Math.abs(distance - settings.range()) > 0.001) {
            throw new AssertionError("Incorrect beam length");
        }

        System.out.println("LASER CALCULATION PASSED");
    }
}