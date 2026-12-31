package com.bill.takx.laser;

import java.util.Objects;

/**
 * Applies terrain collision detection to a calculated laser beam.
 *
 * First calculates the full beam using LaserBeamCalculator.
 *
 * When terrain collision is disabled, the full beam is returned.
 *
 * When enabled, LaserTerrainCollision traces the beam against
 * terrain elevations supplied by LaserTerrainService.
 *
 * The resulting endpoint is the first detected terrain
 * intersection or the original maximum-range endpoint.
 */
public final class LaserTerrainBeamCalculator {

private LaserTerrainBeamCalculator() {}
 
    /**
     * Calculates a laser beam with optional terrain stopping.
     *
     * @param latitude origin latitude in degrees
     * @param longitude origin longitude in degrees
     * @param terrainAltitude terrain elevation in meters
     * @param settings laser configuration parameters
     * @return complete or terrain-clipped beam
     */
    public static LaserBeamCalculator.Beam calculate(
            double latitude,
            double longitude,
            double terrainAltitude,
            LaserSettings settings) {
 
        Objects.requireNonNull(settings);
 
        LaserBeamCalculator.Beam fullBeam =
                LaserBeamCalculator.calculate(
                        latitude,
                        longitude,
                        terrainAltitude,
                        settings);
 
        // Return full range when terrain stopping is disabled.
        if (!settings.terrainCollision()) {
            return fullBeam;
        }
 
        // Trace the beam against sampled terrain elevations.
        LaserTerrainCollision.Result collision =
                LaserTerrainCollision.trace(
                        fullBeam,
                        (lat, lon) ->
                                LaserTerrainService.queryTerrain(
                                        lat, lon).elevation());
 
        if (collision.blocked()) {
            System.out.printf(
                    "LASER TERRAIN COLLISION: %.3f meters%n",
                    collision.distanceMeters());
        }
 
        return new LaserBeamCalculator.Beam(
                fullBeam.origin(),
                collision.endpoint());
    }
}
