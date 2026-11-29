package worldsummits.ramLabs.namespace.services.ws_service;

import android.content.SharedPreferences;
import android.os.Handler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ramLabs.namespace.common.entities.Photo;
import ramLabs.namespace.common.util.ArrayTools;
import worldsummits.ramLabs.namespace.WSApplication;

public class PublishStatusManager {

    private static PublishStatusManager _instance;

    private Handler wsApiUploadsHandler = new Handler();

    private PublishStatusManager() {
    }

    public static PublishStatusManager GetInstance() {
        if (_instance == null)
            _instance = new PublishStatusManager();

        return _instance;
    }

    public List<Photo> LoadPendingImages() {
        List<Photo> pendigPhotos = new ArrayList<>();

        try {
            List<String> jsonPendigPhotos = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(WSApplication.AppSharedPrefs, "pendingPhotos")));
            for (String jsonPendigPhoto : jsonPendigPhotos) {
                Photo photo = Photo.Import(jsonPendigPhoto);
                if (photo != null)
                    pendigPhotos.add(photo);
            }
        } catch (Exception ex) {
            //Log.e(TAG, "LoadPendingImages Error: " + ex.getMessage());
        }

        return pendigPhotos;
    }

    public void SavePendingImages(List<Photo> pendingPhotos) {
        try {

            List<String> jsonPendingPhotos = new ArrayList<>();
            for (Photo photo : pendingPhotos) {
                jsonPendingPhotos.add(photo.Export().toString());
            }

            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();
            ArrayTools.SaveArray(editor, jsonPendingPhotos.toArray(new String[jsonPendingPhotos.size()]), "pendingPhotos");
            editor.apply();

        } catch (Exception ex) {
            //Log.e(TAG, "SavePendingImages Error: " + ex.getMessage());
        }

    }

    public List<String> LoadPendingRouteIds() {
        List<String> pendingRouteIds = new ArrayList<>();

        try {
            pendingRouteIds = new ArrayList<>(Arrays.asList(ArrayTools.loadArray(WSApplication.AppSharedPrefs, "pendigRouteIds")));
        } catch (Exception ex) {
            //Log.e(TAG, "LoadPendingRouteIds Error: " + ex.getMessage());
        }

        return pendingRouteIds;
    }

    public void SavePendingRouteIds(List<String> pendingRouteIds) {
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();
            ArrayTools.SaveArray(editor, pendingRouteIds.toArray(new String[pendingRouteIds.size()]), "pendigRouteIds");
            editor.apply();

        } catch (Exception ex) {
            //Log.e(TAG, "SavePendingRouteIds Error: " + ex.getMessage());
        }

    }

    public void SetHasPendigUploads(boolean hasPendigUploads) {
        try {
            SharedPreferences.Editor editor = WSApplication.AppSharedPrefs.edit();
            editor.putBoolean("hasPendigUploads", hasPendigUploads);
            editor.apply();
        } catch (Exception ex) {
            //Log.e(TAG, "SetHasPendigUploads Error: " + ex.getMessage());
        }
    }

    public boolean HasPendigUploads() {
        boolean hasPendigUploads = false;

        try {
            hasPendigUploads = WSApplication.AppSharedPrefs.getBoolean("hasPendigUploads", hasPendigUploads);
        } catch (Exception ex) {
            //Log.e(TAG, "HasPendigUploads Error: " + ex.getMessage());
        }

        return hasPendigUploads;
    }

    public void ConnectUploadsHandler(Handler handler) {
        wsApiUploadsHandler = handler;
    }

    public void NotifyUpload(int what) {
        if (wsApiUploadsHandler != null)
            wsApiUploadsHandler.sendEmptyMessage(what);
    }
}