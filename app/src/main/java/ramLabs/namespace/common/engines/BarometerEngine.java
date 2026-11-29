//package ramLabs.namespace.common.engines;
//
//import java.lang.ref.WeakReference;
//import java.util.Calendar;
//import java.util.List;
//
//import ramLabs.namespace.common.helpers.InternetConnectionHelper;
//import ramLabs.namespace.common.util.Log;
//import android.content.Context;
//import android.hardware.Sensor;
//import android.hardware.SensorEvent;
//import android.hardware.SensorEventListener;
//import android.hardware.SensorManager;
//import android.location.Location;
//import android.os.Handler;
//import android.os.Message;
//
//public class BarometerEngine {
//	
//	private static BarometerEngine _instance;
//	
//	SensorManager sensorManager;
//	
//	public static boolean BarometerEnabled = false;
//	static float barometricAltitude = -1;
//	public static float altitudeError = 0;
//	static long lastPreciseAltitudeMilis = 0;
//	static final int PreciseAltitudeRefreshMilis = 600000;
//	
//	private Context _context;
//    
//	GetAltitudeHandler altHandler;
//	GetAltitudeTask _getAltitudeTask;
//	
//	private BarometerEngine(Context context) {
//		_context = context;
//	}
//
//	public static BarometerEngine getInstance(Context context) {
//		if (_instance == null)
//			_instance = new BarometerEngine(context);
//
//		return _instance;
//	}
//	
//	public static void ResetBarometer() {
//		altitudeError = 0;
//		lastPreciseAltitudeMilis = 0;
//	}
//	
//	public void EnableBarometer() {
//		try {
//			
//			Log.d("BarometerEngine EnableBarometer ....");
//			
//			if (sensorManager == null)
//			{
//				sensorManager = (SensorManager)_context.getSystemService(Context.SENSOR_SERVICE);
//				
//				List<Sensor> sensors = sensorManager.getSensorList(Sensor.TYPE_PRESSURE);
//				if(sensors.size() > 0) {
//					sensorManager.registerListener(sensorEventListener, sensors.get(0), SensorManager.SENSOR_DELAY_NORMAL);
//					BarometerEnabled = true;
//					Log.d("BarometerEngine EnableBarometer .... Enabled");
//				}
//				else
//					BarometerEnabled = false;
//			}
//			
//		} catch (Exception ex) {
//			Log.e("Error on EnableBarometer,  ", ex);
//			BarometerEnabled = false;
//		}
//	}
//	
//    private final SensorEventListener sensorEventListener = new SensorEventListener() {
//	      public void onSensorChanged(SensorEvent event) {
//	    	try {
//	    		
//	    		Log.d("BarometerEngine onSensorChanged ....");
//	    		
//		        if (event.sensor.getType() == Sensor.TYPE_PRESSURE)
//		        {
//		        	SetBarometricAltitude (SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, event.values[0]));
//		        }
//			} catch (Exception ex) {
//				Log.e("Error on onSensorChanged,  ", ex);
//				BarometerEnabled = false;
//			}
//	    	
//	    	DisableBarometer ();
//	      }
//
//	      public void onAccuracyChanged(Sensor sensor, int accuracy) {
//	    	  Log.d("onAccuracyChanged sensor: " + sensor.getName() + ", acuracy: " + accuracy);
//	      }
//	   	};
//	   	
//   	  public void SetBarometricAltitude (float barAltitude)
//	  {
//      	if (barometricAltitude < 0)
//    		barometricAltitude = barAltitude;
//    	else
//    		barometricAltitude = (barometricAltitude + barAltitude) / 2f;
//	  }
//	   	
//	  public void DisableBarometer ()
//	  {
//		  try {
//
//			if (sensorManager != null)
//			{
//	   			sensorManager.unregisterListener(sensorEventListener);
//	   			sensorManager = null;
//			}
//			
//			Log.d("DisableBarometer: Disabled");
//			
//		} catch (Exception ex) {
//			Log.e("Error on DisableBarometer,  " + ex.getMessage());
//		}
//	  }
//	  
//	  public static boolean IsReady ()
//	  {
//      	return (BarometerEnabled && barometricAltitude > 0);
//	  }
//	  
//	  public static int GetAltitude ()
//	  {
//      	if (BarometerEnabled && barometricAltitude > 0)
//      	{
//      		return (int)barometricAltitude + (int)altitudeError;
//      	}
//      	else
//      		return -1;
//	  }
//	  
//	  public static boolean SetPreciseAltitude (int preciseAltitude)
//	  {
//		final boolean mustSolvePreviousWaypoints = false;
//		
//      	if (BarometerEnabled && barometricAltitude > 0)
//      	{
//      		altitudeError = (preciseAltitude - barometricAltitude);      		
//      		lastPreciseAltitudeMilis = Calendar.getInstance().getTimeInMillis();
//      		Log.d("BarometerEngine SetPreciseAltitude .... preciseAltitude: " + preciseAltitude  + ", barometricAltitude: " + barometricAltitude + ", altitudeError: " + altitudeError);
//      	}
//		
//      	return mustSolvePreviousWaypoints;
//	  }
//	  
//	  public boolean NeedsPreciseAltitude ()
//	  {
//      	if (BarometerEnabled)
//      	{
//      		return lastPreciseAltitudeMilis + PreciseAltitudeRefreshMilis < Calendar.getInstance().getTimeInMillis();
//      	}
//      	else
//      		return false;
//	  }
//	  
//	    public void LocationUpdated(Location location)
//	    {
//	    	try
//	    	{
//	    		Log.d("BarometerEngine LocationUpdated ....");
//	    		
//	    		if (NeedsPreciseAltitude ())
//	    		{
//	    			if (InternetConnectionHelper.isConnectedToInternet(_context))
//	    			{
//	    				Log.d("BarometerEngine GetAltitudeTask call....");
//	    				
//						if (altHandler == null)
//							altHandler = new GetAltitudeHandler(BarometerEngine.this);
//						
//						if (_getAltitudeTask != null)
//						{
//							_getAltitudeTask.cancel(true);
//							_getAltitudeTask = null;
//						}
//						
//						_getAltitudeTask = new GetAltitudeTask(location, altHandler);
//						_getAltitudeTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
//	    			}
//	    			else
//	    				GetAltitudeFromGoogleError();
//	    		}
//		    }
//		    catch (Exception ex)
//		    {
//			    Log.e("BarometerEngine Error on LocationUpdated,  ", ex);
//		    }
//	    }
//	    
//	    private void GetAltitudeFromGoogleError()
//	    {
//	    	Log.d("BarometerEngine GetAltitudeFromGoogleError ....");
//	    	
//	    	lastPreciseAltitudeMilis = Calendar.getInstance().getTimeInMillis();
//	    	if (_getAltitudeTask != null)
//			{
//				_getAltitudeTask.cancel(true);
//				_getAltitudeTask = null;
//			}
//	    }
//	    
//		static class GetAltitudeHandler extends Handler {
//		    private final WeakReference<BarometerEngine> mThis; 
//
//		    GetAltitudeHandler(BarometerEngine _this) {
//		    	mThis = new WeakReference<BarometerEngine>(_this);
//		    }
//		    
//		    @Override
//		    public void handleMessage(Message msg)
//		    {
//		    	BarometerEngine _this = mThis.get();
//		         if (_this != null) {
//		        	 if (msg.what == 0)
//						{
//		        		 	//Call to SetPreciseAltitude done from _getAltitudeTask.DoInBackground()
//							//SetPreciseAltitude((int)GetAltitudeTask.LastSettedLocation.getAltitude());
//						}
//		        	 else
//		        		 _this.GetAltitudeFromGoogleError();
//		         }
//		    }
//		}
//}
