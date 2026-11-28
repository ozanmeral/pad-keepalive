package app.padkeepalive;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.InputDevice;

/**
 * Sends a tiny rumble pulse to every connected gamepad every few seconds.
 * The outgoing Bluetooth traffic keeps the box from putting the controller
 * link into sniff (low-power) mode, which the KS54 can't survive.
 */
public class KeepAliveService extends Service {
    static final String TAG = "PadKeepAlive";
    static final String CHANNEL = "keepalive";
    static final long INTERVAL_MS = 10_000;   // box enters sniff after ~40 s idle
    static final long PULSE_MS = 20;
    static final int PULSE_AMPLITUDE = 1;     // 1..255, as weak as Android allows

    static volatile String lastStatus = "not started";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            pulseAll(KeepAliveService.this, PULSE_MS, PULSE_AMPLITUDE);
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    static String pulseAll(Context ctx, long ms, int amplitude) {
        StringBuilder sb = new StringBuilder();
        int pads = 0, pulsed = 0;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice dev = InputDevice.getDevice(id);
            if (dev == null || dev.isVirtual()) continue;
            int src = dev.getSources();
            boolean isPad = (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                    || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
            if (!isPad) continue;
            pads++;
            Vibrator v = dev.getVibratorManager().getDefaultVibrator();
            boolean has = v != null && v.hasVibrator();
            sb.append(dev.getName()).append(has ? " [rumble OK]" : " [NO rumble]").append('\n');
            if (has) {
                int amp = v.hasAmplitudeControl() ? amplitude : VibrationEffect.DEFAULT_AMPLITUDE;
                v.vibrate(VibrationEffect.createOneShot(ms, amp));
                pulsed++;
            }
        }
        String status = pads == 0 ? "No gamepad connected" : sb.toString().trim();
        lastStatus = status;
        Log.i(TAG, "pads=" + pads + " pulsed=" + pulsed + " :: " + status.replace('\n', ';'));
        return status;
    }

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Keep-alive",
                NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, CHANNEL)
                .setContentTitle("Gamepad keep-alive running")
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true)
                .build();
        startForeground(1, n);
        handler.post(tick);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
