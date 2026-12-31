package com.bill.takx.laser;

/**
 * Geodetic laser geometry utilities.
 *
 * Converts geographic positions to Earth-centered, Earth-fixed (ECEF)
 * coordinates and calculates a laser endpoint using local east,
 * north, and up direction vectors.
 *
 * Azimuth is measured clockwise from north. Positive elevation
 * angles point above the local horizontal plane.
 *
 * Distances and altitudes are expressed in meters.
 */
public final class LaserGeometry {

    private static final double EARTH_RADIUS = 6378137.0;
    private static final double EARTH_E2 = 6.69437999014e-3;

    private LaserGeometry() {}

    public record Point3D(double x, double y, double z) {}

    /**
     * Converts geodetic latitude, longitude, and altitude to ECEF.
     *
     * Uses WGS84 ellipsoid parameters.
     *
     * @param latitude geodetic latitude in degrees
     * @param longitude longitude in degrees
     * @param altitude altitude above the reference ellipsoid in meters
     * @return Earth-centered Cartesian coordinates in meters
     */
    public static Point3D geographicToECEF(
            double latitude,
            double longitude,
            double altitude) {

        double lat = Math.toRadians(latitude);
        double lon = Math.toRadians(longitude);

        double sinLat = Math.sin(lat);
        double cosLat = Math.cos(lat);

        double n = EARTH_RADIUS /
                Math.sqrt(1 - EARTH_E2 * sinLat * sinLat);

        return new Point3D(
                (n + altitude) * cosLat * Math.cos(lon),
                (n + altitude) * cosLat * Math.sin(lon),
                (n * (1 - EARTH_E2) + altitude) * sinLat
        );
    }

    /**
     * Calculates the laser endpoint in ECEF coordinates.
     *
     * The local east-north-up direction is transformed into ECEF,
     * then multiplied by the requested slant range.
     *
     * @param latitude origin latitude in degrees
     * @param longitude origin longitude in degrees
     * @param altitude origin altitude in meters
     * @param azimuth clockwise direction from north in degrees
     * @param elevation vertical angle in degrees
     * @param range three-dimensional beam length in meters
     * @return calculated endpoint in ECEF coordinates
     */
    public static Point3D calculateEndpoint(
            double latitude,
            double longitude,
            double altitude,
            double azimuth,
            double elevation,
            double range) {

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180
                || !Double.isFinite(altitude)
                || !Double.isFinite(azimuth) || azimuth < 0 || azimuth > 360
                || !Double.isFinite(elevation) || elevation < -90 || elevation > 90
                || !Double.isFinite(range) || range < 0 || range > 20000) {
            throw new IllegalArgumentException("Invalid laser geometry input");
        }

        Point3D origin =
                geographicToECEF(latitude, longitude, altitude);

        double lat = Math.toRadians(latitude);
        double lon = Math.toRadians(longitude);
        double az = Math.toRadians(azimuth);
        double el = Math.toRadians(elevation);

        // Resolve the beam direction into local ENU components.
        double east = Math.cos(el) * Math.sin(az);
        double north = Math.cos(el) * Math.cos(az);
        double up = Math.sin(el);

        // Rotate the local direction vector into ECEF coordinates.
        double dx =
                -Math.sin(lon) * east
                - Math.sin(lat) * Math.cos(lon) * north
                + Math.cos(lat) * Math.cos(lon) * up;

        double dy =
                Math.cos(lon) * east
                - Math.sin(lat) * Math.sin(lon) * north
                + Math.cos(lat) * Math.sin(lon) * up;

        double dz =
                Math.cos(lat) * north
                + Math.sin(lat) * up;

        return new Point3D(
                origin.x() + range * dx,
                origin.y() + range * dy,
                origin.z() + range * dz
        );
    }

    public static void main(String[] args) {

        Point3D origin = geographicToECEF(40.0, -111.0, 1500.0);

        Point3D endpoint = calculateEndpoint(
                40.0, -111.0, 1500.0,
                90.0, 0.0, 5000.0
        );

        double distance = Math.sqrt(
                Math.pow(endpoint.x() - origin.x(), 2)
                + Math.pow(endpoint.y() - origin.y(), 2)
                + Math.pow(endpoint.z() - origin.z(), 2)
        );

        System.out.printf("Beam length: %.3f meters%n", distance);

        if (Math.abs(distance - 5000.0) > 0.001) {
            throw new AssertionError("Incorrect beam length");
        }

        System.out.println("Geometry test PASSED");
    }
}