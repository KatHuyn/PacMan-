import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;

/**
 * Sinh các hiệu ứng âm thanh ngắn bằng cách tạo PCM byte array
 * và phát qua javax.sound.sampled.Clip. Không cần file .wav rời.
 */
public class SoundFx {

    private static final float SAMPLE_RATE = 22050f;
    private static boolean enabled = true;

    public static void setEnabled(boolean v) {
        enabled = v;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** Beep ngắn cao -> dùng khi ăn food */
    public static void playEatFood() {
        playTone(880, 40, 0.25, Wave.SQUARE);
    }

    /** Tiếng nổ: noise giảm tần số */
    public static void playExplosion() {
        playNoise(220, 0.6);
    }

    /** Tiếng teleport: sweep tần số tăng */
    public static void playTeleport() {
        playSweep(400, 1400, 220, 0.35, Wave.SINE);
    }

    /** Tiếng ăn fruit / power pellet: 2 nốt */
    public static void playFruit() {
        playTone(660, 80, 0.3, Wave.TRIANGLE);
        playToneDelayed(990, 100, 0.3, Wave.TRIANGLE, 80);
    }

    /** Tiếng ăn ghost (frightened) */
    public static void playEatGhost() {
        playTone(220, 80, 0.35, Wave.SAW);
        playToneDelayed(440, 120, 0.35, Wave.SAW, 80);
    }

    /** Tiếng achievement unlock - 3 nốt tăng dần */
    public static void playAchievement() {
        playTone(660, 70, 0.3, Wave.TRIANGLE);
        playToneDelayed(880, 70, 0.3, Wave.TRIANGLE, 70);
        playToneDelayed(1320, 120, 0.35, Wave.TRIANGLE, 140);
    }

    /** Tiếng mất mạng */
    public static void playDeath() {
        playSweep(800, 80, 600, 0.4, Wave.SAW);
    }

    // ==== Internals ====
    private enum Wave { SINE, SQUARE, TRIANGLE, SAW }

    private static void playToneDelayed(double freq, int durationMs, double volume,
                                         Wave wave, int delayMs) {
        new Thread(() -> {
            try {
                Thread.sleep(delayMs);
            } catch (InterruptedException ignored) {}
            playTone(freq, durationMs, volume, wave);
        }, "sfx-delayed").start();
    }

    private static void playTone(double freq, int durationMs, double volume, Wave wave) {
        if (!enabled) return;
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] buf = new byte[samples];
        for (int i = 0; i < samples; i++) {
            double t = i / SAMPLE_RATE;
            double v = sample(wave, freq, t);
            // ADSR đơn giản: attack 5%, release 30%
            double env = envelope(i, samples, 0.05, 0.3);
            buf[i] = (byte) (v * volume * env * 127);
        }
        playBytes(buf);
    }

    private static void playSweep(double f1, double f2, int durationMs,
                                   double volume, Wave wave) {
        if (!enabled) return;
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] buf = new byte[samples];
        double phase = 0;
        for (int i = 0; i < samples; i++) {
            double prog = i / (double) samples;
            double f = f1 + (f2 - f1) * prog;
            phase += 2 * Math.PI * f / SAMPLE_RATE;
            double v;
            switch (wave) {
                case SQUARE:   v = Math.signum(Math.sin(phase)); break;
                case TRIANGLE: v = (2 / Math.PI) * Math.asin(Math.sin(phase)); break;
                case SAW:      v = (phase / Math.PI) % 2 - 1; break;
                default:       v = Math.sin(phase);
            }
            double env = envelope(i, samples, 0.05, 0.3);
            buf[i] = (byte) (v * volume * env * 127);
        }
        playBytes(buf);
    }

    private static void playNoise(double startFreq, double volume) {
        if (!enabled) return;
        int durationMs = 320;
        int samples = (int) (SAMPLE_RATE * durationMs / 1000.0);
        byte[] buf = new byte[samples];
        java.util.Random rnd = new java.util.Random();
        double last = 0;
        for (int i = 0; i < samples; i++) {
            // noise low-pass đơn giản để có cảm giác "BUM"
            double n = (rnd.nextDouble() * 2 - 1);
            last = last * 0.85 + n * 0.15;
            double prog = i / (double) samples;
            double env = (1 - prog) * (1 - prog); // decay nhanh
            buf[i] = (byte) (last * volume * env * 127);
        }
        playBytes(buf);
    }

    private static double sample(Wave wave, double freq, double t) {
        double phase = 2 * Math.PI * freq * t;
        switch (wave) {
            case SQUARE:   return Math.signum(Math.sin(phase));
            case TRIANGLE: return (2 / Math.PI) * Math.asin(Math.sin(phase));
            case SAW:      return (phase / Math.PI) % 2 - 1;
            default:       return Math.sin(phase);
        }
    }

    private static double envelope(int i, int total, double attack, double release) {
        double prog = i / (double) total;
        if (prog < attack) return prog / attack;
        if (prog > 1 - release) return (1 - prog) / release;
        return 1.0;
    }

    private static void playBytes(byte[] buf) {
        try {
            AudioFormat fmt = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);
            DataLine.Info info = new DataLine.Info(Clip.class, fmt);
            Clip clip = (Clip) AudioSystem.getLine(info);
            clip.open(fmt, buf, 0, buf.length);
            clip.addLineListener(ev -> {
                if (ev.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception e) {
            // im lặng nếu hệ thống không có audio
        }
    }
}
