package me.theoria.barlinex.domain.ads;

import android.app.Application;

import com.google.android.gms.ads.MobileAds;

public class BarLineXApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        MobileAds.initialize(this);
    }
}
