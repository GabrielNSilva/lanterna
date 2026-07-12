package app.lanterna;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Screen as a light source: white (brightness by gesture), SOS, strobe and police. */
public class ScreenActivity extends Activity {

    public static final String EXTRA_MODE = "mode";
    public static final int MODE_WHITE = 0;
    public static final int MODE_SOS = 1;
    public static final int MODE_STROBE = 2;
    public static final int MODE_POLICE = 3;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int RED = 0xFFFF1B1B;
    private static final int BLUE = 0xFF1B6BFF;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private TextView hint;
    private int mode;
    private int step;
    private float brightness = 1f;
    private float downY;
    private float startBrightness;
    private int[] colors;
    private long[] durs;

    private final Runnable patternStep = new Runnable() {
        @Override public void run() {
            root.setBackgroundColor(colors[step]);
            handler.postDelayed(this, durs[step]);
            step = (step + 1) % colors.length;
        }
    };

    private final Runnable fadeHint = new Runnable() {
        @Override public void run() {
            hint.animate().alpha(0f).setDuration(600).start();
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_WHITE);

        root = new FrameLayout(this);
        root.setBackgroundColor(mode == MODE_POLICE ? RED : WHITE);

        hint = new TextView(this);
        hint.setText(R.string.screen_hint);
        hint.setTextColor(0x998A8F99);
        hint.setTextSize(13f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        lp.bottomMargin = Math.round(48 * getResources().getDisplayMetrics().density);
        root.addView(hint, lp);
        setContentView(root);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams p = getWindow().getAttributes();
            p.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(p);
        }
        setBrightness(1f);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        root.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downY = e.getY();
                    startBrightness = brightness;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float delta = (downY - e.getY()) / (root.getHeight() * 0.75f);
                    setBrightness(startBrightness + delta);
                    showHint(Math.round(brightness * 100) + "%");
                    return true;
            }
            return true;
        });

        setupPattern();
        handler.postDelayed(fadeHint, 4000);
    }

    private void setupPattern() {
        switch (mode) {
            case MODE_SOS:
                durs = Torch.SOS_PATTERN;
                colors = new int[durs.length];
                for (int i = 0; i < colors.length; i++) colors[i] = i % 2 == 0 ? WHITE : BLACK;
                break;
            case MODE_STROBE:
                durs = new long[]{45, 45};
                colors = new int[]{WHITE, BLACK};
                break;
            case MODE_POLICE:
                // 3 red flashes, then 3 blue
                durs = new long[]{80, 60, 80, 60, 80, 140, 80, 60, 80, 60, 80, 140};
                colors = new int[]{RED, BLACK, RED, BLACK, RED, BLACK,
                        BLUE, BLACK, BLUE, BLACK, BLUE, BLACK};
                break;
            default:
                return; // static white screen
        }
        handler.post(patternStep);
    }

    private void setBrightness(float v) {
        brightness = Math.max(0.02f, Math.min(1f, v));
        WindowManager.LayoutParams p = getWindow().getAttributes();
        p.screenBrightness = brightness;
        getWindow().setAttributes(p);
    }

    private void showHint(String text) {
        hint.setText(text);
        hint.animate().cancel();
        hint.setAlpha(1f);
        handler.removeCallbacks(fadeHint);
        handler.postDelayed(fadeHint, 1200);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}
