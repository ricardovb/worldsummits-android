package worldsummits.ramLabs.namespace.mvp.views.adapters;

import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.List;

import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.mvp.models.MenuItem;

public class ListPopupWindowAdapter extends BaseAdapter {

    private final Context context;
    private final List<MenuItem> items;

    public ListPopupWindowAdapter(Context context, List<MenuItem> items) {
        this.context = context;
        this.items = items;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        MenuItem item = items.get(position);

        convertView = inflater.inflate(R.layout.menu_item_normal, parent, false);
        TextView normal = (TextView) convertView.findViewById(R.id.normal);
        normal.setText(item.getTitle());

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            normal.setTextColor(Color.GRAY);
        }

        return convertView;
    }

    @Override
    public Object getItem(int index) {
        return items.get(index);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getCount() {
        return items.size();
    }
}
