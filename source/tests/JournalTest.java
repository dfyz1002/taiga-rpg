package taiga;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Run with -ea and Gson on the classpath. No game installation needed. */
public class JournalTest {
    public static void main(String[] args) throws IOException {
        if (!JournalTest.class.desiredAssertionStatus()) throw new IllegalStateException("Use -ea");
        Path dir = Files.createTempDirectory("taiga-test");
        Path file = dir.resolve("world.json"), bak = dir.resolve("world.json.bak");
        try {
            Progress fresh = Progress.load(file);
            for (var goal : Progress.Goal.values()) assert !fresh.claim(goal);
            fresh.save(file);
            assert Files.exists(bak);
            Files.writeString(file, """
                {"rank":[1,2],"known":[true,true,true],"active":2,"race":2,"points":3,
                 "seen":["taiga:goblin","taiga:orc"],"gifts":["uselessreptile:wyvern"]}
                """);
            Progress p = Progress.load(file);
            assert p.race == 2 && p.active == 2 && p.rank[1] == 2 && p.rank[3] == 0;
            assert p.known.length == Progress.SPELLS && !p.known[5];
            assert !p.claim(Progress.Goal.CAMPS);
            Progress copy = p.snapshot();
            p.seen.add("taiga:troll");
            for (int i = 0; i < 9; i++) p.seen.add("test:" + i);
            p.known[4] = p.known[5] = true;
            for (var goal : Progress.Goal.values()) {
                assert p.claim(goal);
                assert !p.claim(goal);
            }
            assert copy.seen.size() == 2 && !copy.known[5] && copy.claimed.isEmpty();
            p.save(file);
            p = Progress.load(file);
            assert p.points == 8;
            assert p.available(8)==false;
            p.job=3;
            assert p.available(8) && !p.available(10);
            p.talents=(1<<8)|(1<<9)|(1<<10);
            assert !p.available(11) && p.available(12);
            p.known[27]=true;
            p.mastery[27]=13;
            p.pin(27);
            p.save(file);
            p=Progress.load(file);
            assert p.spec(3,0) && p.wheel[1]==27 && p.mastery[27]==13 && p.known[27];
            for(int i=0;i<7;i++)for(int j=0;j<7;j++){
                assert Elements.combine(i,j,false)==Elements.combine(j,i,false);
                if(i==j)assert Elements.combine(i,j,false)==Elements.Reaction.NONE;
            }
            assert Elements.combine(1,2,true)==Elements.Reaction.SHATTER;
            assert Elements.combine(6,1,false)==Elements.Reaction.FREEZE;
            assert Elements.combine(2,6,false)==Elements.Reaction.CHAIN;
            for (var goal : Progress.Goal.values()) assert !p.claim(goal);
            p.active = 4;
            p.save(file);
            Files.writeString(file, "{");
            p = Progress.load(file);
            assert p.recovered && p.active == 2 && p.points == 8;
            assert !p.claim(Progress.Goal.FRIEND);
            p.save(file);
            assert !Progress.load(file).recovered;
            Files.delete(file);
            assert Progress.load(file).points == 8;
            Files.writeString(file, "{\"race\":99,\"known\":[true],\"rank\":[1]}");
            Files.writeString(bak, "broken");
            try {
                Progress.load(file);
                throw new AssertionError("Corruption ignored");
            } catch (IOException expected) {
                assert Files.readString(file).contains("99") && Files.readString(bak).equals("broken");
            }
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(bak);
            Files.deleteIfExists(dir);
        }
        int[][] forward = {{0,1},{-1,0},{0,-1},{1,0}};
        for (boolean mine : new boolean[]{true,false}) {
            for (int q = 0; q < 4; q++) {
                int dx = forward[q][0], dz = forward[q][1];
                for (int side : new int[]{-1,1}) {
                    int distance = mine ? 10 : -6;
                    int x = dx * distance + dz * side, z = dz * distance - dx * side;
                    int face = Patrol.facing(mine, (a,b) -> a == x && b == z);
                    assert face == q;
                    int steps = mine ? 4 : 8;
                    assert Patrol.destination(mine, face, 0).equals(new Patrol.Offset(dx*steps, dz*steps));
                    assert Patrol.destination(mine, face, 6).equals(new Patrol.Offset(0,0));
                }
            }
            assert Patrol.facing(mine, (a,b) -> false) == -1;
            assert Patrol.destination(mine, -1, 0).equals(new Patrol.Offset(0,0));
        }
        System.out.println("Journal and patrol checks passed");
    }
}
