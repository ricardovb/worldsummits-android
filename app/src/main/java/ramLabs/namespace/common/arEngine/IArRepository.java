package ramLabs.namespace.common.arEngine;

import android.location.Location;

import java.util.List;

public interface IArRepository <T> {

    List<T> getItems (Location location);

}
