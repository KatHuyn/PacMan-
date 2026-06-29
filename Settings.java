import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.HashMap;
import java.util.Map;

/**
 * Luu cau hinh nguoi choi giua cac lan choi:
 *  - sound: on/off
 *  - difficulty: do kho cuoi cung da chon
 *  - volume: 0..100 (tham so tuong lai, hien tai SoundFx khong dung)
 */
public class Settings {

    private static final String FILE = System.getProperty("user.home") + File.separator + ".pacman-java-settings.txt";

    private final Map<String, String> kv = new HashMap<>();

    public Settings() {
        load();
    }

    private void load() {
        try (BufferedReader br = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                kv.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        } catch (Exception ignored) {}
    }

    public void save() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE))) {
            for (Map.Entry<String, String> e : kv.entrySet()) {
                bw.write(e.getKey() + "=" + e.getValue());
                bw.newLine();
            }
        } catch (Exception ignored) {}
    }

    public boolean getBool(String key, boolean def) {
        String v = kv.get(key);
        if (v == null) return def;
        return "true".equalsIgnoreCase(v) || "1".equals(v);
    }

    public int getInt(String key, int def) {
        String v = kv.get(key);
        if (v == null) return def;
        try { return Integer.parseInt(v); } catch (Exception e) { return def; }
    }

    public void setBool(String key, boolean v) {
        kv.put(key, Boolean.toString(v));
        save();
    }

    public void setInt(String key, int v) {
        kv.put(key, Integer.toString(v));
        save();
    }
}
