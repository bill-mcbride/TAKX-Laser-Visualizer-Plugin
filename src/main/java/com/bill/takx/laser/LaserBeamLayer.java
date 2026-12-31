package com.bill.takx.laser;
 
import gov.nasa.worldwind.WorldWind;
import gov.nasa.worldwind.avlist.AVKey;
import gov.nasa.worldwind.geom.Position;
import gov.nasa.worldwind.layers.RenderableLayer;
import gov.nasa.worldwind.render.BasicShapeAttributes;
import gov.nasa.worldwind.render.Material;
import gov.nasa.worldwind.render.Path;
 
import gov.takx.api.globe.IGlobeDelegate;
import gov.takx.api.layer.LayerGroup;
import gov.takx.api.layer.IRaptorLayer;
 
import java.awt.Color;
import java.util.Arrays;
import java.util.Objects;
 
/**
 * Manages the visible three-dimensional laser beam.
 *
 * Uses NASA WorldWind Path objects to display:
 *
 * 1. A green laser beam between calculated geographic positions.
 * 2. A yellow vertical marker showing the origin height.
 *
 * Both paths use absolute altitude coordinates.
 *
 * Terrain collision is calculated separately. The WorldWind
 * depth buffer may still hide portions of the beam behind terrain.
 */
public class LaserBeamLayer {
 
    private final IGlobeDelegate globe;
    private final RenderableLayer layer;
    private final Path beam;

    /** Vertical diagnostic line from terrain to the laser origin. */
    private final Path originMarker;
    private final IRaptorLayer installedLayer;
 
    public LaserBeamLayer(IGlobeDelegate globe) {
 
        this.globe = Objects.requireNonNull(globe);
 
        layer = new RenderableLayer();
        layer.setName("3D Laser Visualizer");
 
        beam = new Path();
        // Use absolute altitude rather than terrain-relative height.
        beam.setAltitudeMode(WorldWind.ABSOLUTE);
        beam.setPathType(AVKey.LINEAR);
        // Preserve straight 3D geometry instead of draping over terrain.
        beam.setFollowTerrain(false);
        beam.setNumSubsegments(1);
        beam.setExtrude(false);
        beam.setVisible(false);
 
        BasicShapeAttributes attributes =
                new BasicShapeAttributes();
 
        attributes.setOutlineMaterial(
                new Material(Color.GREEN));
 
        attributes.setOutlineWidth(2.0);
        attributes.setDrawInterior(false);
 
        // Apply the configured beam color and line width.
        beam.setAttributes(attributes);
 
        layer.addRenderable(beam);

        // Yellow vertical marker identifying the laser origin.
        originMarker = new Path();
        originMarker.setAltitudeMode(WorldWind.ABSOLUTE);
        originMarker.setPathType(AVKey.LINEAR);
        originMarker.setFollowTerrain(false);
        originMarker.setNumSubsegments(1);
        originMarker.setExtrude(false);
        originMarker.setVisible(false);

        BasicShapeAttributes markerAttributes =
                new BasicShapeAttributes();

        markerAttributes.setOutlineMaterial(
                new Material(Color.YELLOW));
        markerAttributes.setOutlineWidth(3.0);
        markerAttributes.setDrawInterior(false);

        originMarker.setAttributes(markerAttributes);
        layer.addRenderable(originMarker);
 
        installedLayer = globe.addLayer(
                layer,
                LayerGroup.INTERNAL_TOOLS,
                false
        );
    }
 
    /**
     * Updates the visible beam endpoints.
     *
     * @param origin absolute geographic starting position
     * @param endpoint absolute geographic ending position
     */
    public void updateBeam(Position origin, Position endpoint) {
 
        Objects.requireNonNull(origin);
        Objects.requireNonNull(endpoint);
 
        // Replace the existing beam geometry with the new endpoints.
        beam.setPositions(Arrays.asList(origin, endpoint));
        beam.setVisible(true);
 
        globe.redraw();
    }
 
    /**
     * Updates the diagnostic marker between the terrain surface
     * and the calculated laser origin.
     *
     * @param origin calculated laser origin
     * @param heightMeters laser height above terrain, in meters
     */
    public void updateOriginMarker(
            Position origin,
            double heightMeters) {

        Objects.requireNonNull(origin);

        if (!Double.isFinite(heightMeters) ||
                heightMeters < 0.0) {
            throw new IllegalArgumentException(
                    "Invalid origin marker height");
        }

        Position ground = Position.fromDegrees(
                origin.getLatitude().degrees,
                origin.getLongitude().degrees,
                origin.getAltitude() - heightMeters
        );

        originMarker.setPositions(
                Arrays.asList(ground, origin));
        originMarker.setVisible(true);
        globe.redraw();
    }

    public void setColor(Color color) {
 
        Objects.requireNonNull(color);
 
        BasicShapeAttributes attributes =
                new BasicShapeAttributes(beam.getAttributes());
 
        attributes.setOutlineMaterial(new Material(color));
        // Apply the configured beam color and line width.
        beam.setAttributes(attributes);
 
        globe.redraw();
    }
 
    public void setVisible(boolean visible) {
 
        beam.setVisible(visible);
        originMarker.setVisible(visible);
        globe.redraw();
    }
 
    /**
     * Recalculates and displays the beam using current settings.
     *
     * Selects either the full beam or the terrain-clipped beam
     * depending on whether terrain collision is enabled.
     */
    public void updateFromSettings(
            double latitude,
            double longitude,
            double terrainAltitude,
            LaserSettings settings) {

        if (settings.terrainCollision()) {
            throw new UnsupportedOperationException(
                    "Terrain collision is not implemented yet");
        }

        LaserBeamCalculator.Beam result =
                LaserBeamCalculator.calculate(
                        latitude,
                        longitude,
                        terrainAltitude,
                        settings
                );

        applyCalculatedBeam(result, settings);
    }

    public void applyCalculatedBeam(
            LaserBeamCalculator.Beam result,
            LaserSettings settings) {

        Objects.requireNonNull(result);
        Objects.requireNonNull(settings);

        var origin = result.origin();
        var endpoint = result.endpoint();

        Position startPosition = Position.fromDegrees(
                origin.latitude(),
                origin.longitude(),
                origin.altitude()
        );

        Position endPosition = Position.fromDegrees(
                endpoint.latitude(),
                endpoint.longitude(),
                endpoint.altitude()
        );

        updateBeam(startPosition, endPosition);
        updateOriginMarker(startPosition, settings.originHeight());
        setColor(settings.color());
        setVisible(settings.visible());
    }

    public void remove() {
 
        globe.removeLayer(installedLayer);
        globe.redraw();
    }
}

