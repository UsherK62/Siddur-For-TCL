package com.pureflip.siddur;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * One-shot coarse location: snap to the nearest city in {@link Cities#ALL}.
 * The chosen city is stored like any other city pick and is not requested again at launch.
 */
final class LocateCity {
    static final int REQ = 71;
    static final long TIMEOUT_MS = 8000L;

    interface Callback {
        void found(Cities.City city);
        void failed(String key);
    }

    private final Activity activity;
    private final Callback callback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LocationManager lm;
    private LocationListener listener;
    private boolean finished;

    LocateCity(Activity activity, Callback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    static boolean granted(Activity a) {
        if (Build.VERSION.SDK_INT < 23) {
            return true;
        }
        return a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Starts the lookup, or requests the permission first. */
    void start() {
        if (Build.VERSION.SDK_INT >= 23 && !granted(this.activity)) {
            this.activity.requestPermissions(new String[] {Manifest.permission.ACCESS_COARSE_LOCATION}, REQ);
            return;
        }
        look();
    }

    void onPermission(int requestCode, int[] grantResults) {
        if (requestCode != REQ) {
            return;
        }
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            look();
        } else {
            doneFail("placeDenied");
        }
    }

    void cancel() {
        stop();
        this.finished = true;
    }

    private void look() {
        if (this.finished) {
            return;
        }
        try {
            this.lm = (LocationManager) this.activity.getSystemService(Activity.LOCATION_SERVICE);
            Location last = lastKnown();
            if (last != null) {
                doneFound(last);
                return;
            }
            if (this.lm == null) {
                doneFail("noPlace");
                return;
            }
            this.listener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    if (location != null) {
                        doneFound(location);
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {
                }

                @Override
                public void onProviderEnabled(String provider) {
                }

                @Override
                public void onProviderDisabled(String provider) {
                }
            };
            boolean asked = false;
            for (String p : new String[] {LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
                try {
                    if (this.lm.isProviderEnabled(p)) {
                        this.lm.requestSingleUpdate(p, this.listener, Looper.getMainLooper());
                        asked = true;
                    }
                } catch (SecurityException | IllegalArgumentException ignored) {
                }
            }
            if (!asked) {
                doneFail("noPlace");
                return;
            }
            this.handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    doneFail("noPlace");
                }
            }, TIMEOUT_MS);
        } catch (SecurityException e) {
            doneFail("placeDenied");
        } catch (RuntimeException e) {
            doneFail("noPlace");
        }
    }

    private Location lastKnown() {
        if (this.lm == null) {
            return null;
        }
        Location best = null;
        for (String p : new String[] {LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
            try {
                Location loc = this.lm.getLastKnownLocation(p);
                if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                    best = loc;
                }
            } catch (SecurityException | IllegalArgumentException ignored) {
                }
        }
        return best;
    }

    private void doneFound(Location loc) {
        if (this.finished) {
            return;
        }
        stop();
        this.finished = true;
        this.callback.found(Cities.nearest(loc.getLatitude(), loc.getLongitude()));
    }

    private void doneFail(String key) {
        if (this.finished) {
            return;
        }
        stop();
        this.finished = true;
        this.callback.failed(key);
    }

    private void stop() {
        this.handler.removeCallbacksAndMessages(null);
        if (this.lm != null && this.listener != null) {
            try {
                this.lm.removeUpdates(this.listener);
            } catch (RuntimeException ignored) {
            }
        }
        this.listener = null;
    }
}
