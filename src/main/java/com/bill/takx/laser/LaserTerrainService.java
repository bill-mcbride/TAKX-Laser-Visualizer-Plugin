package com.bill.takx.laser;

import com.atakmap.map.elevation.ElevationManager;
import com.atakmap.coremap.maps.coords.GeoPointMetaData;

public final class LaserTerrainService {

    private LaserTerrainService() {}

    public record TerrainResult(
            double latitude,
            double longitude,
            double elevation,
            String source) {}

    public static TerrainResult queryTerrain(
            double latitude,
            double longitude) {

        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
                || !Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid geographic coordinates");
        }

        var parameters = new ElevationManager.QueryParameters();
        var metadata = new GeoPointMetaData();

        double elevation = ElevationManager.getElevation(
                latitude,
                longitude,
                parameters,
                metadata
        );

        if (!Double.isFinite(elevation)) {
            throw new IllegalStateException(
                    "No valid terrain elevation available at this location");
        }

        return new TerrainResult(
                latitude,
                longitude,
                elevation,
                metadata.getAltitudeSource()
        );
    }
}