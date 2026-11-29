package ramLabs.namespace.common.arEngine.entities;

import android.location.Location;
import androidx.annotation.NonNull;

import ramLabs.namespace.common.entities.WayPoint;
import ramLabs.namespace.common.util.LocationTools;
import ramLabs.namespace.common.util.Metrics;

public class ArWayPoint extends ArPoint implements Comparable<WayPoint> {

    public final int Index;
    public int size = -1;
    public int alpha;

    public ArWayPoint(WayPoint wp) {
        super(wp.latitude, wp.longitude, wp.altitude);

        Index = wp.Index;
    }

    public ArWayPoint(WayPoint wp, Location location) {
        super(wp.latitude, wp.longitude, wp.altitude);
        Index = wp.Index;

        setViewerLocation(location);
    }

    public int compareTo(ArWayPoint wayPoint) {
        if (this.Index < wayPoint.Index) {
            return +1;
        } else if (this.Index == wayPoint.Index) {
            return 0;
        } else
            return -1;
    }

    public int compareTo(@NonNull WayPoint wayPoint) {
        if (this.Index < wayPoint.Index) {
            return +1;
        } else if (this.Index == wayPoint.Index) {
            return 0;
        } else
            return -1;
    }

    public int GetSize() {
        if (size < 0) {
            size = (int)((Metrics.Width / 4f) * LocationTools.getDistanceScaleRatio(distance));
        }

        return size;
    }
}