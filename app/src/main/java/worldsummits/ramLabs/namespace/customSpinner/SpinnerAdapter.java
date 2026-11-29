package worldsummits.ramLabs.namespace.customSpinner;

import android.app.Activity;
import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;

import worldsummits.ramLabs.namespace.PublishRouteActivity;
import worldsummits.ramLabs.namespace.R;

/*****
 * Adapter class extends with ArrayAdapter
 ******/
public class SpinnerAdapter extends ArrayAdapter<SpinnerModel> {

    private final Activity activity;
    private final ArrayList<SpinnerModel> data;
    private final Resources res;
    private final LayoutInflater inflater;

    /*************
     * SpinnerAdapter Constructor
     *****************/
    public SpinnerAdapter(
            PublishRouteActivity activitySpinner,
            int textViewResourceId,
            ArrayList<SpinnerModel> objects,
            Resources resLocal
    ) {
        super(activitySpinner, textViewResourceId, objects);

        /********** Take passed values **********/
        activity = activitySpinner;
        data = objects;
        res = resLocal;

        /***********  Layout inflator to call external xml layout () **********************/
        inflater = (LayoutInflater) activity.getSystemService(Context.LAYOUT_INFLATER_SERVICE);

    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return getCustomView(position, convertView, parent);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return getCustomView(position, convertView, parent);
    }

    // This funtion called for each row ( Called data.size() times )
    private View getCustomView(int position, View convertView, ViewGroup parent) {

        /********** Inflate spinner_rows.xml file for each row ( Defined below ) ************/
        View row = inflater.inflate(R.layout.spinner_rows, parent, false);

        /***** Get each Model object from Arraylist ********/

        final SpinnerModel spinnerModel = data.get(position);

        TextView label = (TextView) row.findViewById(R.id.company);
        TextView sub = (TextView) row.findViewById(R.id.sub);
        ImageView companyLogo = (ImageView) row.findViewById(R.id.image);

        // Set values for spinner each row 
        label.setText(spinnerModel.getName());
        sub.setText(spinnerModel.getDesc());
        companyLogo.setImageResource(res.getIdentifier
                ("worldsummits.ramLabs.namespace:drawable/"
                        + spinnerModel.getImage(), null, null));

        return row;
    }
}