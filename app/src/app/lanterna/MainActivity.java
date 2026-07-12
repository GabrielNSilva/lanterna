package app.lanterna;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {

    private Torch torch;
    private ImageButton power;
    private TextView status, chipSos, chipStrobe, dimLabel;
    private SeekBar dim;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        torch = new Torch(this);
        torch.setListener(this::update);

        power = findViewById(R.id.power);
        status = findViewById(R.id.status);
        chipSos = findViewById(R.id.chipSos);
        chipStrobe = findViewById(R.id.chipStrobe);
        dim = findViewById(R.id.dim);
        dimLabel = findViewById(R.id.dimLabel);

        power.setOnClickListener(v -> {
            torch.setMode(torch.getMode() == Torch.MODE_OFF ? Torch.MODE_ON : Torch.MODE_OFF);
            update();
        });
        chipSos.setOnClickListener(v -> {
            torch.setMode(torch.getMode() == Torch.MODE_SOS ? Torch.MODE_OFF : Torch.MODE_SOS);
            update();
        });
        chipStrobe.setOnClickListener(v -> {
            torch.setMode(torch.getMode() == Torch.MODE_STROBE ? Torch.MODE_OFF : Torch.MODE_STROBE);
            update();
        });

        if (torch.supportsDimming()) {
            dim.setMax(torch.getMaxLevel() - 1);
            dim.setProgress(torch.getLevel() - 1);
            dim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    if (fromUser) torch.setLevel(p + 1);
                }
                @Override public void onStartTrackingTouch(SeekBar s) { }
                @Override public void onStopTrackingTouch(SeekBar s) { }
            });
        } else {
            dim.setVisibility(View.GONE);
            dimLabel.setVisibility(View.GONE);
        }

        if (!torch.hasFlash()) {
            power.setEnabled(false);
            chipSos.setEnabled(false);
            chipStrobe.setEnabled(false);
            power.setAlpha(0.35f);
            chipSos.setAlpha(0.35f);
            chipStrobe.setAlpha(0.35f);
            status.setText(R.string.no_flash);
        }

        findViewById(R.id.btnScreenWhite).setOnClickListener(v -> openScreen(ScreenActivity.MODE_WHITE));
        findViewById(R.id.btnScreenSos).setOnClickListener(v -> openScreen(ScreenActivity.MODE_SOS));
        findViewById(R.id.btnScreenStrobe).setOnClickListener(v -> openScreen(ScreenActivity.MODE_STROBE));
        findViewById(R.id.btnScreenPolice).setOnClickListener(v -> openScreen(ScreenActivity.MODE_POLICE));

        update();
    }

    private void openScreen(int mode) {
        startActivity(new Intent(this, ScreenActivity.class)
                .putExtra(ScreenActivity.EXTRA_MODE, mode));
    }

    private void update() {
        if (!torch.hasFlash()) return;
        int m = torch.getMode();
        power.setActivated(m != Torch.MODE_OFF);
        chipSos.setSelected(m == Torch.MODE_SOS);
        chipStrobe.setSelected(m == Torch.MODE_STROBE);
        int txt = m == Torch.MODE_ON ? R.string.torch_on
                : m == Torch.MODE_SOS ? R.string.sos_running
                : m == Torch.MODE_STROBE ? R.string.strobe_running
                : R.string.tap_on;
        status.setText(txt);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        // Steady light stays on after leaving (expected flashlight behavior);
        // patterns (SOS/strobe) are stopped so the LED can't get stuck on.
        if (isFinishing() && (torch.getMode() == Torch.MODE_SOS || torch.getMode() == Torch.MODE_STROBE)) {
            torch.setMode(Torch.MODE_OFF);
        }
    }
}
