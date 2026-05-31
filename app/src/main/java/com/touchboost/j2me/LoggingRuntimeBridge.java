package com.touchboost.j2me;

import android.util.Log;

import com.touchboost.core.J2meRuntimeBridge;

public class LoggingRuntimeBridge implements J2meRuntimeBridge {
    private static final String TAG = "J2meRuntime";

    @Override
    public void onKeyDown(int keyCode) {
        Log.d(TAG, "key down: " + keyCode);
    }

    @Override
    public void onKeyUp(int keyCode) {
        Log.d(TAG, "key up: " + keyCode);
    }
}
