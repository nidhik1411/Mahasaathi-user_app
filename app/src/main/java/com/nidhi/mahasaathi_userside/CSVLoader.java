package com.nidhi.mahasaathi_userside;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import com.google.android.gms.maps.model.LatLng;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;

public class CSVLoader {

    public static HashMap<Integer, LatLng> loadZoneLocations(Context context) {
        HashMap<Integer, LatLng> map = new HashMap<>();
        try {
            AssetManager am = context.getAssets();
            InputStream is = am.open("locations.csv");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));

            String line;
            reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                int zone = Integer.parseInt(parts[0]);
                double lat = Double.parseDouble(parts[1]);
                double lng = Double.parseDouble(parts[2]);

                map.put(zone, new LatLng(lat, lng));
            }
        } catch (Exception e) {
            Log.e("CSVLoader", "Error loading CSV: " + e.getMessage());
        }
        return map;
    }
}
