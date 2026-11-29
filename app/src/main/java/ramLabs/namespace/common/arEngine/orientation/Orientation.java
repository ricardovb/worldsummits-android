package ramLabs.namespace.common.arEngine.orientation;

import ramLabs.namespace.common.util.Metrics;

public class Orientation {
    private int _zAdjust = 90;
    public float Bearing = 0;
    public float Heading = 0;
    public float Gliding = 0;

    public Orientation() {
        Bearing = 0;
        Heading = 0;
        Gliding = 0;
    }

    public Orientation(float bearing, float heading, float gliding) {
        Bearing = bearing;
        Heading = heading;
        Gliding = gliding;

        if (Metrics.IsWideScreen)
            _zAdjust = 0;
        else
            _zAdjust = 90;
    }

    public double GetFinalGliding() {
        return Gliding + _zAdjust;
    }
}
