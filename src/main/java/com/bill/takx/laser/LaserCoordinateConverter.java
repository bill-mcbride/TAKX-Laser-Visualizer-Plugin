package com.bill.takx.laser;

public final class LaserCoordinateConverter {

    private static final double A = 6378137.0;
    private static final double E2 = 6.69437999014e-3;
    private static final double B =
            A * Math.sqrt(1.0 - E2);

    private LaserCoordinateConverter() {}

    public record GeographicPoint(
            double latitude,
            double longitude,
            double altitude) {}

    public static GeographicPoint toGeographic(
            LaserGeometry.Point3D point) {

        double x = point.x();
        double y = point.y();
        double z = point.z();

        if (!Double.isFinite(x) || !Double.isFinite(y)
                || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Invalid ECEF coordinates");
        }

        double p = Math.hypot(x, y);

        if (p < 1e-8) {
            if (Math.abs(z) < 1e-8) {
                throw new IllegalArgumentException("Earth center is undefined");
            }

            return new GeographicPoint(
                    z >= 0 ? 90.0 : -90.0,
                    0.0,
                    Math.abs(z) - B
            );
        }

        double longitude = Math.atan2(y, x);
        double latitude = Math.atan2(z, p * (1.0 - E2));

        for (int i = 0; i < 12; i++) {
            double sinLat = Math.sin(latitude);

            double n = A /
                    Math.sqrt(1.0 - E2 * sinLat * sinLat);

            double next = Math.atan2(
                    z + E2 * n * sinLat, p);

            if (Math.abs(next - latitude) < 1e-13) {
                latitude = next;
                break;
            }

            latitude = next;
        }

        double sinLat = Math.sin(latitude);
        double n = A /
                Math.sqrt(1.0 - E2 * sinLat * sinLat);

        double altitude;

        if (Math.abs(Math.cos(latitude)) > 1e-8) {
            altitude = p / Math.cos(latitude) - n;
        } else {
            altitude = z / sinLat - n * (1.0 - E2);
        }

        return new GeographicPoint(
                Math.toDegrees(latitude),
                Math.toDegrees(longitude),
                altitude
        );
    }

    public static void main(String[] args) {

        var original = LaserGeometry.geographicToECEF(
                40.0, -111.0, 1500.0);

        var recovered = toGeographic(original);

        System.out.printf(
                "Latitude: %.6f%nLongitude: %.6f%nAltitude: %.3f m%n",
                recovered.latitude(),
                recovered.longitude(),
                recovered.altitude()
        );

        if (Math.abs(recovered.latitude() - 40.0) > 1e-7
                || Math.abs(recovered.longitude() + 111.0) > 1e-7
                || Math.abs(recovered.altitude() - 1500.0) > 0.001) {
            throw new AssertionError("Coordinate conversion failed");
        }

        System.out.println("Coordinate conversion PASSED");
    }
}