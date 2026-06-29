import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

/**
 * Quan ly thanh tuu (achievements):
 *  - Load tu file achievements.txt
 *  - Save khi unlock
 *  - Tra ve toast (text + icon) cho cac unlock moi
 */
public class Achievements {

    public static final String ID_FIRST_BLOOD = "first_kill";       // an con ma dau tien
    public static final String ID_GHOST_FEAST = "ghost_feast";      // an 4 ma trong 1 lan frightened
    public static final String ID_NO_DEATH = "no_death_level";      // hoan thanh mot man khong chet
    public static final String ID_BOSS_BEATEN = "boss_beaten";      // qua mot man co boss
    public static final String ID_SCORE_5K = "score_5k";            // diem >= 5000
    public static final String ID_LEVEL_5 = "level_5";              // den man 5
    public static final String ID_TELEPORT_USED = "teleport_used";  // dung teleport lan dau
    public static final String ID_DASH_USED = "dash_used";          // dung dash lan dau
    public static final String ID_GHOST_EATER = "ghost_eater";      // an combo cap 1600
    public static final String ID_EOD = "eod_technician";           // dash pha 3+ bom 1 luc

    private static final String FILE = System.getProperty("user.home") + File.separator + ".pacman-java-achievements.txt";

    private final HashSet<String> unlocked = new HashSet<>();
    private final List<Toast> toasts = new LinkedList<>();

    public static class Toast {
        public String title;
        public String desc;
        public int ticksLeft;
        public final int totalTicks;

        Toast(String t, String d) {
            this.title = t;
            this.desc = d;
            this.totalTicks = 100;     // 5s @ 20Hz
            this.ticksLeft = totalTicks;
        }
    }

    public Achievements() {
        load();
    }

    private void load() {
        try (BufferedReader br = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) unlocked.add(line);
            }
        } catch (Exception ignored) {}
    }

    private void save() {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE))) {
            for (String id : unlocked) {
                bw.write(id);
                bw.newLine();
            }
        } catch (Exception ignored) {}
    }

    public boolean isUnlocked(String id) {
        return unlocked.contains(id);
    }

    public int unlockedCount() { return unlocked.size(); }

    public int totalCount() { return 10; }

    /** Unlock an achievement; returns true if it was newly unlocked. */
    public boolean unlock(String id, String title, String desc) {
        if (unlocked.contains(id)) return false;
        unlocked.add(id);
        save();
        toasts.add(new Toast(title, desc));
        SoundFx.playAchievement();
        return true;
    }

    /** Decrement toast lifetimes; remove expired ones. */
    public void tick() {
        java.util.Iterator<Toast> it = toasts.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            t.ticksLeft--;
            if (t.ticksLeft <= 0) it.remove();
        }
    }

    public List<Toast> activeToasts() {
        return new ArrayList<>(toasts);
    }
}
