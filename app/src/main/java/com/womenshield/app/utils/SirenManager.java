package com.womenshield.app.utils;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class SirenManager {
    private static final MutableLiveData<Boolean> isPlayingData = new MutableLiveData<>(false);
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static boolean playing = false;
    private static boolean highTone = true;
    private static ToneGenerator toneGenerator;
    private static Vibrator vibrator;

    private static final Runnable sirenLoop = new Runnable() {
        @Override
        public void run() {
            if (!playing) return;
            try {
                if (toneGenerator != null) {
                    toneGenerator.startTone(
                            highTone ? ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK : ToneGenerator.TONE_CDMA_HIGH_L,
                            440
                    );
                }
            } catch (Exception ignored) {}
            highTone = !highTone;
            handler.postDelayed(this, 480L);
        }
    };

    public static LiveData<Boolean> observePlaying() {
        return isPlayingData;
    }

    public static boolean toggle(Context context) {
        if (playing) {
            stop();
            return false;
        } else {
            start(context);
            return true;
        }
    }

    public static void start(Context context) {
        if (playing) return;
        playing = true;
        isPlayingData.postValue(true);

        try {
            AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0);
            }
        } catch (Exception ignored) {}

        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        } catch (Exception ignored) {}

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vm.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            long[] pattern = {0, 450, 200, 450};
            if (vibrator != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception ignored) {}

        handler.post(sirenLoop);
    }

    public static void stop() {
        playing = false;
        isPlayingData.postValue(false);
        handler.removeCallbacks(sirenLoop);
        try {
            if (toneGenerator != null) {
                toneGenerator.stopTone();
                toneGenerator.release();
            }
        } catch (Exception ignored) {}
        toneGenerator = null;
        try {
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception ignored) {}
        vibrator = null;
    }
}
