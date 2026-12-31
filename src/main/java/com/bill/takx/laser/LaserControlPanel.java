package com.bill.takx.laser;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class LaserControlPanel extends JPanel {

    private final JSlider azimuthSlider = new JSlider(0, 360, 0);
    private final JSlider elevationSlider = new JSlider(-90, 90, 0);
    private final JSlider rangeSlider = new JSlider(0, 20000, 5000);

    private final JSpinner azimuthValue =
            new JSpinner(new SpinnerNumberModel(0.0, 0.0, 360.0, 0.1));
    private final JSpinner elevationValue =
            new JSpinner(new SpinnerNumberModel(0.0, -90.0, 90.0, 0.1));
    private final JSpinner rangeValue =
            new JSpinner(new SpinnerNumberModel(5000.0, 0.0, 20000.0, 1.0));

    private final JSpinner heightValue =
            new JSpinner(new SpinnerNumberModel(1.5, 0.0, 10000.0, 0.1));

    private final JComboBox<String> colorChoice =
            new JComboBox<>(new String[]{"Green", "Red", "Blue", "Yellow"});

    private final JCheckBox collisionCheck =
            new JCheckBox("Stop beam at terrain", false);

    private final JCheckBox visibleCheck =
            new JCheckBox("Beam visible", true);

    private final JButton selectOriginButton =
            new JButton("Select Origin on Map");

    private boolean updating = false;

    public LaserControlPanel(Consumer<LaserSettings> onChange, Runnable onSelectOrigin) {

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        addControl("Azimuth (degrees)", azimuthSlider, azimuthValue);
        addControl("Elevation (degrees)", elevationSlider, elevationValue);
        addControl("Range (meters)", rangeSlider, rangeValue);

        JPanel heightRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        heightRow.add(new JLabel("Origin height (m AGL):"));
        heightRow.add(heightValue);
        add(heightRow);

        JPanel colorRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        colorRow.add(new JLabel("Beam color:"));
        colorRow.add(colorChoice);
        add(colorRow);

        add(visibleCheck);
        add(selectOriginButton);

        selectOriginButton.addActionListener(e -> onSelectOrigin.run());

        collisionCheck.setEnabled(true);
        collisionCheck.setToolTipText(
                "Terrain collision will be available in a future version");
        add(collisionCheck);

        connect(azimuthSlider, azimuthValue, onChange);
        connect(elevationSlider, elevationValue, onChange);
        connect(rangeSlider, rangeValue, onChange);

        heightValue.addChangeListener(e -> notifyChange(onChange));
        colorChoice.addActionListener(e -> notifyChange(onChange));
        visibleCheck.addActionListener(e -> notifyChange(onChange));
        collisionCheck.addActionListener(e -> notifyChange(onChange));
    }

    private void addControl(String title, JSlider slider, JSpinner spinner) {

        JPanel row = new JPanel(new BorderLayout(5, 5));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 75));
        row.setBorder(BorderFactory.createTitledBorder(title));

        spinner.setPreferredSize(new Dimension(90, 28));
        row.add(slider, BorderLayout.CENTER);
        row.add(spinner, BorderLayout.EAST);

        add(row);
    }

    private void connect(
            JSlider slider,
            JSpinner spinner,
            Consumer<LaserSettings> onChange) {

        slider.addChangeListener(e -> {
            if (updating) return;
            updating = true;
            spinner.setValue((double) slider.getValue());
            updating = false;
            notifyChange(onChange);
        });

        spinner.addChangeListener(e -> {
            if (updating) return;
            updating = true;
            slider.setValue((int) Math.round(
                    ((Number) spinner.getValue()).doubleValue()));
            updating = false;
            notifyChange(onChange);
        });
    }

    private void notifyChange(Consumer<LaserSettings> onChange) {

        Color color = switch (colorChoice.getSelectedIndex()) {
            case 1 -> Color.RED;
            case 2 -> Color.BLUE;
            case 3 -> Color.YELLOW;
            default -> Color.GREEN;
        };

        LaserSettings settings = new LaserSettings(
                ((Number) azimuthValue.getValue()).doubleValue(),
                ((Number) elevationValue.getValue()).doubleValue(),
                ((Number) rangeValue.getValue()).doubleValue(),
                ((Number) heightValue.getValue()).doubleValue(),
                color,
                collisionCheck.isSelected(),
                visibleCheck.isSelected()
        );

        onChange.accept(settings);
    }
}