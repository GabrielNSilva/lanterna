package app.lanterna;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Controls the camera flash LED: on/off, strength (Android 13+), SOS and strobe. */
public class Torch {

    public interface Listener { void onChanged(); }

    public static final int MODE_OFF = 0;
    public static final int MODE_ON = 1;
    public static final int MODE_SOS = 2;
    public static final int MODE_STROBE = 3;

    private static final long DOT = 220, DASH = 660, GAP = 220, LGAP = 660, WGAP = 1500;
    public static final long[] SOS_PATTERN = {
            DOT, GAP, DOT, GAP, DOT, LGAP,
            DASH, GAP, DASH, GAP, DASH, LGAP,
            DOT, GAP, DOT, GAP, DOT, WGAP };
    public static final long[] STROBE_PATTERN = { 45, 45 };

    private final CameraManager cm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String camId;
    private int maxLevel = 1;
    private int level = 1;
    private int mode = MODE_OFF;
    private int step;
    private Listener listener;

    private final Runnable patternStep = new Runnable() {
        @Override public void run() {
            long[] p = mode == MODE_SOS ? SOS_PATTERN : STROBE_PATTERN;
            apply(step % 2 == 0);
            handler.postDelayed(this, p[step]);
            step = (step + 1) % p.length;
        }
    };

    public Torch(Context ctx) {
        cm = (CameraManager) ctx.getApplicationContext().getSystemService(Context.CAMERA_SERVICE);
        try {
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics c = cm.getCameraCharacteristics(id);
                if (Boolean.TRUE.equals(c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    camId = id;
                    if (Build.VERSION.SDK_INT >= 33) {
                        Integer max = c.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                        Integer def = c.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL);
                        if (max != null && max > 1) {
                            maxLevel = max;
                            level = (def != null && def > 0) ? def : max;
                        }
                    }
                    break;
                }
            }
            if (camId != null) {
                // Keeps state in sync with external toggles (e.g. quick settings)
                cm.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override public void onTorchModeChanged(String id, boolean enabled) {
                        if (!id.equals(camId) || mode == MODE_SOS || mode == MODE_STROBE) return;
                        int m = enabled ? MODE_ON : MODE_OFF;
                        if (m != mode) {
                            mode = m;
                            if (listener != null) listener.onChanged();
                        }
                    }
                }, handler);
            }
        } catch (Exception ignored) { }
    }

    public boolean hasFlash() { return camId != null; }
    public boolean supportsDimming() { return maxLevel > 1; }
    public int getMaxLevel() { return maxLevel; }
    public int getLevel() { return level; }
    public int getMode() { return mode; }
    public void setListener(Listener l) { listener = l; }

    public void setLevel(int l) {
        level = Math.max(1, Math.min(maxLevel, l));
        if (mode == MODE_ON) apply(true);
    }

    public void setMode(int m) {
        if (camId == null) return;
        handler.removeCallbacks(patternStep);
        step = 0;
        mode = m;
        if (m == MODE_ON) apply(true);
        else if (m == MODE_OFF) apply(false);
        else patternStep.run();
    }

    private void apply(boolean on) {
        try {
            if (on && Build.VERSION.SDK_INT >= 33 && maxLevel > 1) {
                cm.turnOnTorchWithStrengthLevel(camId, level);
            } else {
                cm.setTorchMode(camId, on);
            }
        } catch (Exception ignored) { }
    }
}
