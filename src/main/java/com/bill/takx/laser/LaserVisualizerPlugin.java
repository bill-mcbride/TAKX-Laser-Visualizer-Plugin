package com.bill.takx.laser;

import gov.takx.api.plugin.app.AAppPlugin;
import gov.takx.platform.ui.ComponentDescriptorBuilder;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.CancellationException;
import gov.takx.api.plugin.annotations.AppPlugin;
import gov.takx.api.plugin.annotations.PluginSpecification;
import gov.takx.api.plugin.annotations.PluginDescriptor;

@AppPlugin(
    spec = @PluginSpecification(
        family = "com.bill.takx",
        type = "laser-visualizer",
        version = "1.0.8",
        iconPath = "laser-icon.png"
    ),
    descriptor = @PluginDescriptor(
        name = "3D Laser Visualizer",
        description = "Interactive 3D laser beam visualization for TAKX",
        vendor = "Bill McBride"
    )
)
public class LaserVisualizerPlugin extends AAppPlugin {

    private LaserSettings settings = LaserSettings.defaults();

    private double originLatitude = 40.0;
    private double originLongitude = -111.0;
    private LaserBeamLayer laserLayer;
    private LaserControlPanel controlPanel;
    private boolean running = false;
    private final AtomicLong terrainRequestId = new AtomicLong(0);
    private SwingWorker<LaserBeamCalculator.Beam, Void> terrainWorker;
    private java.awt.Component originSelectionComponent;
    private java.awt.event.MouseAdapter originSelectionListener;

    public LaserVisualizerPlugin() {
        super();
    }

    @Override
    protected void onDelegateInjected() {
        super.onDelegateInjected();
        System.out.println("3D Laser Visualizer initialized");
    }

    @Override
    public void start() throws Exception {
        running = true;

        delegate.getGlobeManager().doWhenGlobeReady(globe -> {
            if (!running || laserLayer != null) {
                return;
            }

            if (globe != delegate.getGlobeManager().getPrimaryGlobeDelegate()) {
                return;
            }

            laserLayer = new LaserBeamLayer(globe);

            controlPanel = new LaserControlPanel(newSettings -> {
                settings = newSettings;
                requestBeamUpdate();
              
            }, this::beginOriginSelection);

            var descriptor = new ComponentDescriptorBuilder(
                    controlPanel,
                    "3D Laser Controls"
            )
                    .setToolbarButtonVisible(true)
                    .setParentScrollingEnabled(true)
                    .setCloseable(true)
                    .build();

            delegate.getUISpaceManager().addComponent(
                    descriptor,
                    controlPanel
            );

            System.out.println("LASER CONTROL PANEL ATTACHED");

            System.out.println("3D Laser layer attached to TAKX globe");
            requestBeamUpdate();
            System.out.println("LASER BEAM DISPLAY REQUESTED");
        });
    }

    @Override
    public void stop() throws Exception {
        running = false;
        terrainRequestId.incrementAndGet();

        if (terrainWorker != null) {
            terrainWorker.cancel(true);
            terrainWorker = null;
        }

        cancelOriginSelection();

        if (controlPanel != null) {
            delegate.getUISpaceManager().removeComponent(controlPanel);
            controlPanel = null;
        }

        if (laserLayer != null) {
            laserLayer.remove();
            laserLayer = null;
        }

        System.out.println("3D Laser Visualizer stopped");
    }


    @Override
    public void shutdown() throws Exception {
        stop();
        System.out.println("3D Laser Visualizer shutdown");
    }
    private void cancelOriginSelection() {
        if (originSelectionComponent != null &&
                originSelectionListener != null) {

            originSelectionComponent.removeMouseListener(
                    originSelectionListener
            );
        }

        originSelectionComponent = null;
        originSelectionListener = null;
    }
    private void beginOriginSelection() {
        if (!running || laserLayer == null) {
            System.out.println("LASER: Plugin is not ready for origin selection");
            return;
        }

        cancelOriginSelection();
        var globe = delegate.getGlobeManager().getPrimaryGlobeDelegate();
        var component = globe.getWorldWindow().getComponent();

        java.awt.event.MouseAdapter listener =
                new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getButton() != java.awt.event.MouseEvent.BUTTON1) {
                    return;
                }

                var point = globe.getGlobeLocationFromPoint(event.getPoint());

                if (point == null) {
                    System.out.println("LASER: No terrain at selected point");
                    return;
                }

                try {
                    var terrain = LaserTerrainService.queryTerrain(
                            point.getLatitude(),
                            point.getLongitude()
                    );

                   
                    originLatitude = terrain.latitude();
                    originLongitude = terrain.longitude();

                    requestBeamUpdate();
                    System.out.printf(
                            "LASER ORIGIN SELECTED: %.6f, %.6f%n",
                            originLatitude,
                            originLongitude
                    );

                    cancelOriginSelection();

                } catch (Exception e) {
                    System.err.println(
                            "LASER ORIGIN SELECTION FAILED: " + e.getMessage()
                    );
                }
            }
        };

        originSelectionComponent = component;
        originSelectionListener = listener;
        component.addMouseListener(listener);
        System.out.println("LASER: Click terrain to select origin");
    }
    private void requestBeamUpdate() {
 
    long requestId = terrainRequestId.incrementAndGet();
 
    if (terrainWorker != null) {
        terrainWorker.cancel(true);
        terrainWorker = null;
    }
 
    if (!running || laserLayer == null) {
        return;
    }
 
    final double latitude = originLatitude;
    final double longitude = originLongitude;
    final LaserSettings currentSettings = settings;
    final LaserBeamLayer currentLayer = laserLayer;
 
    if (!currentSettings.visible()) {
        currentLayer.setVisible(false);
        return;
    }
 
    terrainWorker =
            new SwingWorker<LaserBeamCalculator.Beam, Void>() {
 
        @Override
        protected LaserBeamCalculator.Beam doInBackground()
                throws Exception {
 
            var terrain = LaserTerrainService.queryTerrain(
                    latitude, longitude);
 
            if (isCancelled()) {
                return null;
            }
 
            return LaserTerrainBeamCalculator.calculate(
                    latitude,
                    longitude,
                    terrain.elevation(),
                    currentSettings);
        }
 
        @Override
        protected void done() {
 
            if (isCancelled()
                    || requestId != terrainRequestId.get()
                    || !running
                    || laserLayer != currentLayer) {
                return;
            }
 
            try {
                var result = get();
 
                if (result != null) {
                    currentLayer.applyCalculatedBeam(
                            result, currentSettings);
                }
 
            } catch (CancellationException e) {
                // An updated request replaced this calculation.
 
            } catch (Exception e) {
                currentLayer.setVisible(false);
                System.err.println(
                        "LASER TERRAIN UPDATE FAILED: "
                        + e.getMessage());
            }
        }
    };
 
    terrainWorker.execute();
}
        public LaserSettings getSettings() {
        return settings;
    }
}
