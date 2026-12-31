package taiga;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Persistent journal data. Keep the 1.0 names and the order of ranks and spells. */
final class Progress {
    private static final Gson JSON = new Gson();
    Set<String> seen = new HashSet<>(), gifts = new HashSet<>(), claimed = new HashSet<>();
    int[] rank = new int[4];
    static final int SPELLS = 28;
    boolean[] known = new boolean[SPELLS];
    int[] mastery = new int[SPELLS], wheel = {0,-1,-1,-1,-1,-1,-1,-1};
    int job = -1, talents, style, schema = 2;
    transient int charge, combat, dodge, blessing, ultimate, staff = -1;
    transient String condition = "";
    Progress(){ known[0] = true; }

    boolean has(int node){ return (talents & (1 << node)) != 0; }
    boolean spec(int id, int branch){ return job == id && has(10 + branch); }
    int capacity(){ return 100 + 20*rank[1] + (has(0)?30:0); }
    static final int[] parents = {-1,-1,0,0,1,1,2,3,-1,-1,8,9,-2,4,5};
    boolean available(int i){
        if(i<0 || i>=parents.length || has(i) || Integer.bitCount(talents)>=9) return false;
        if(i>=8 && i<=12 && job<0) return false;
        if((i==10 && has(11)) || (i==11 && has(10))) return false;
        int parent=parents[i];
        return parent==-2 ? has(10)||has(11) : parent<0 || has(parent);
    }
    void pin(int i){
        if(i<0||i>=SPELLS||!known[i])return;
        for(int j=0;j<wheel.length;j++)if(wheel[j]==i){wheel[j]=-1;return;}
        for(int j=0;j<wheel.length;j++)if(wheel[j]<0){wheel[j]=i;return;}
        wheel[style++%wheel.length]=i;
    }
    int active, points, race = -1;
    transient int turn, mana = 100, cd, heat;
    transient String notice = "";
    transient boolean recovered;

    enum Goal {
        SPELLS(3), TRACKS(12), FRIEND(1), CAMPS(3), DEPTHS(2);
        final int target;
        Goal(int target) { this.target = target; }
    }

    int count(Goal goal) {
        return switch (goal) {
            case SPELLS -> {
                int n = 0;
                for (boolean learned : known) if (learned) n++;
                yield n;
            }
            case TRACKS -> seen.size();
            case FRIEND -> gifts.size();
            case CAMPS -> (seen.contains("taiga:orc") ? 1 : 0)
                    + (seen.contains("taiga:goblin") ? 1 : 0)
                    + (seen.contains("taiga:troll") ? 1 : 0);
            case DEPTHS -> (known[4] ? 1 : 0) + (known[5] ? 1 : 0);
        };
    }

    boolean claim(Goal goal) {
        if (count(goal) < goal.target || !claimed.add(goal.name())) return false;
        points++;
        return true;
    }

    private static Progress read(Path path) throws IOException {
        Progress p;
        try {
            var data = JsonParser.parseString(Files.readString(path));
            if (!data.isJsonObject() || !data.getAsJsonObject().has("known")
                    || !data.getAsJsonObject().has("rank"))
                throw new IOException("Incomplete journal: " + path);
            p = JSON.fromJson(data, Progress.class);
        } catch (JsonParseException e) {
            throw new IOException("Invalid journal: " + path, e);
        }
        if (p == null || p.rank == null || p.known == null || p.seen == null
                || p.gifts == null || p.claimed == null || p.seen.contains(null)
                || p.gifts.contains(null) || p.claimed.contains(null) || p.rank.length > 4
                || p.known.length > SPELLS || p.schema>2 || p.mastery==null || p.wheel==null || p.wheel.length!=8 || p.job< -1 || p.job>7 || p.talents<0 || p.talents>=32768 || p.race < -1 || p.race > 3 || p.points < 0
                || Arrays.stream(p.rank).anyMatch(r -> r < 0 || r > 3))
            throw new IOException("Invalid progress: " + path);
        p.rank = Arrays.copyOf(p.rank, 4);
        p.known = Arrays.copyOf(p.known, SPELLS);
        p.mastery = Arrays.copyOf(p.mastery, SPELLS);
        for(int i=0;i<8;i++)if(p.wheel[i]<0||p.wheel[i]>=SPELLS||!p.known[p.wheel[i]])p.wheel[i]=-1;
        p.known[0] = true;
        p.style = Math.floorMod(p.style,8);
        for(int i=0;i<SPELLS;i++)p.mastery[i]=Math.clamp(p.mastery[i],0,30);
        if (p.active < 0 || p.active >= p.known.length || !p.known[p.active]) p.active = 0;
        return p;
    }

    private static Path backup(Path file) {
        return file.resolveSibling(file.getFileName() + ".bak");
    }

    static Progress load(Path file) throws IOException {
        Path bak = backup(file);
        if (Files.notExists(file) && Files.notExists(bak)) return new Progress();
        try {
            return read(file);
        } catch (IOException failure) {
            if (!Files.exists(bak)) throw failure;
            Progress p = read(bak);
            p.recovered = true;
            return p;
        }
    }

    private static void replace(Path file, String data) throws IOException {
        Path tmp = Files.createTempFile(file.getParent(), "taiga-", ".tmp");
        try {
            Files.writeString(tmp, data);
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    void save(Path file) throws IOException {
        String data = JSON.toJson(this);
        if (!recovered) {
            replace(backup(file), Files.exists(file) ? Files.readString(file) : data);
        }
        replace(file, data);
        recovered = false;
    }

    Progress snapshot() {
        Progress p = new Progress();
        p.seen = Set.copyOf(seen);
        p.gifts = Set.copyOf(gifts);
        p.claimed = Set.copyOf(claimed);
        p.rank = rank.clone();
        p.known = known.clone();
        p.mastery=mastery.clone(); p.wheel=wheel.clone(); p.job=job; p.talents=talents;
        p.charge=charge; p.combat=combat; p.dodge=dodge; p.blessing=blessing;
        p.ultimate=ultimate; p.condition=condition; p.staff=staff;
        p.active = active;
        p.race = race;
        p.points = points;
        p.mana = mana;
        p.cd = cd;
        p.notice = notice;
        return p;
    }
}
