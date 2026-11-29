package worldsummits.ramLabs.namespace.mvp.views.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;

import ramLabs.namespace.common.util.image.ImageLoader;
import worldsummits.ramLabs.namespace.R;
import worldsummits.ramLabs.namespace.RouteImagesActivity;

public class ImageAdapter extends BaseAdapter {

    private final RouteImagesActivity activity;
    private final String[] data;
    private static LayoutInflater inflater = null;
    public final ImageLoader imageLoader;

    public ImageAdapter(RouteImagesActivity a, String[] d) {
        activity = a;
        data = d;
        inflater = (LayoutInflater) activity.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        imageLoader = new ImageLoader(activity);
    }

    public int getCount() {
        return data.length;
    }

    public Object getItem(int position) {
        return position;
    }

    public long getItemId(int position) {
        return position;
    }

    public static class ViewHolder {
        public ImageView image;
        public String path;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        View vi = convertView;
        ViewHolder holder;
        if (convertView == null) {
            vi = inflater.inflate(R.layout.photo, null);
            holder = new ViewHolder();
            holder.image = (ImageView) vi.findViewById(R.id.image);
            holder.path = data[position];
            vi.setTag(holder);
        } else
            holder = (ViewHolder) vi.getTag();

        holder.image.setTag(data[position]);
        imageLoader.DisplayImage(data[position], activity, holder.image);

        vi.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                activity.ShowConfirmDelete(v);
            }
        });

        return vi;
    }
}