package app.padkeepalive;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            status.setText("Keep-alive is running.\n\n" + KeepAliveService.lastStatus);
            handler.postDelayed(this, 2000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        startForegroundService(new Intent(this, KeepAliveService.class));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(80, 80, 80, 80);

        TextView title = new TextView(this);
        title.setText("Pad Keep-Alive");
        title.setTextSize(32);
        root.addView(title);

        status = new TextView(this);
        status.setTextSize(20);
        status.setPadding(0, 40, 0, 40);
        root.addView(status);

        Button test = new Button(this);
        test.setText("Test rumble (strong, 0.5 s)");
        test.setOnClickListener(v -> KeepAliveService.pulseAll(this, 500, 255));
        root.addView(test);

        TextView hint = new TextView(this);
        hint.setText("You can leave this screen; it keeps running in the background and starts on boot.");
        hint.setPadding(0, 40, 0, 0);
        root.addView(hint);

        setContentView(root);
        test.requestFocus();
    }

    @Override protected void onResume() { super.onResume(); handler.post(refresh); }
    @Override protected void onPause() { handler.removeCallbacks(refresh); super.onPause(); }
}
