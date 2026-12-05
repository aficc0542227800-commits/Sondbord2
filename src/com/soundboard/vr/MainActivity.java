package com.soundboard.vr;

import android.app.Activity;
import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ScrollView;

import java.util.Random;

public class MainActivity extends Activity {

    private MediaPlayer player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        // Set media volume to maximum so the headset mic can pick the sound up.
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.setStreamVolume(AudioManager.STREAM_MUSIC,
                am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        grid.setPadding(dp(16), dp(16), dp(16), dp(16));

        // Built-in synthesized sounds (no files needed).
        addButton(grid, "Beep", () -> tone(440, 440, 0.4, false));
        addButton(grid, "High Beep", () -> tone(1000, 1000, 0.4, false));
        addButton(grid, "Siren", () -> tone(600, 1300, 1.2, false));
        addButton(grid, "Boing", () -> tone(900, 150, 0.6, false));
        addButton(grid, "Laser", () -> tone(2000, 200, 0.35, false));
        addButton(grid, "Noise", () -> tone(0, 0, 0.5, true));

        // Your own sounds: any file in assets/sounds/ becomes a button.
        try {
            String[] files = getAssets().list("sounds");
            if (files != null) {
                for (final String f : files) {
                    String label = f.contains(".") ? f.substring(0, f.lastIndexOf('.')) : f;
                    addButton(grid, label, () -> playAsset(f));
                }
            }
        } catch (Exception ignored) {
        }

        addButton(grid, "STOP", this::stopAsset);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(20, 20, 30));
        scroll.addView(grid);
        setContentView(scroll);
    }

    private void addButton(GridLayout grid, String text, final Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        b.setMinHeight(dp(140));
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(v -> action.run());

        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        grid.addView(b, lp);
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void playAsset(String name) {
        stopAsset();
        try {
            AssetFileDescriptor afd = getAssets().openFd("sounds/" + name);
            player = new MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.prepare();
            player.start();
        } catch (Exception ignored) {
        }
    }

    private void stopAsset() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    private void tone(final double f0, final double f1, final double secs, final boolean noise) {
        new Thread(() -> {
            try {
                int rate = 22050;
                int n = (int) (rate * secs);
                short[] buf = new short[n];
                double phase = 0;
                Random rnd = new Random();
                for (int i = 0; i < n; i++) {
                    double t = (double) i / n;
                    double f = f0 + (f1 - f0) * t;
                    phase += 2 * Math.PI * f / rate;
                    double env = Math.min(1.0, Math.min(t * 20, (1 - t) * 10));
                    double s = noise ? (rnd.nextDouble() * 2 - 1) : Math.sin(phase);
                    buf[i] = (short) (s * env * 30000);
                }
                AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(rate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(n * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                at.write(buf, 0, n);
                at.play();
                Thread.sleep((long) (secs * 1000) + 300);
                at.release();
            } catch (Exception ignored) {
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        stopAsset();
        super.onDestroy();
    }
}
