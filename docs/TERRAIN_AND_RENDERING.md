# Terrain Intersection and Rendering

## Terrain Elevation
The plugin currently uses the standard TAKX terrain elevation source.

## Terrain Intersection
The beam is evaluated along its projected path to identify terrain intersections.

During development, terrain sampling was adjusted to approximately 10-meter intervals.

## Terrain Stopping
When enabled, terrain stopping attempts to terminate the beam at the first detected intersection.

Terrain elevation accuracy and sampling resolution can influence the resulting endpoint.

## Terrain Occlusion
Terrain stopping and visual occlusion are different behaviors.

Terrain stopping changes the calculated beam endpoint.

Visual occlusion occurs when terrain blocks the viewer's line of sight to part of the beam.

A beam may therefore appear discontinuous even when its calculated geometry remains unchanged.

## Map Tilt and Rotation
Testing showed that beam visibility can change when the map is tilted or rotated, particularly at low origin heights.

At greater origin heights, the beam generally remained visible during the observed tests.

## Future Investigation
- Distinguish terrain occlusion from rendering defects.
- Validate terrain collision accuracy.
- Investigate beam visibility at low origin heights.
- Evaluate rendering behavior during map movement.
