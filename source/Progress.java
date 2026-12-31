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
    boolean[] known = {true, false, false, false, false, false};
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
                || p.known.length > 6 || p.race < -1 || p.race > 3 || p.points < 0
                || Arrays.stream(p.rank).anyMatch(r -> r < 0 || r > 3))
            throw new IOException("Invalid progress: " + path);
        p.rank = Arrays.copyOf(p.rank, 4);
        p.known = Arrays.copyOf(p.known, 6);
        p.known[0] = true;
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
        p.active = active;
        p.race = race;
        p.points = points;
        p.mana = mana;
        p.cd = cd;
        p.notice = notice;
        return p;
    }
}
