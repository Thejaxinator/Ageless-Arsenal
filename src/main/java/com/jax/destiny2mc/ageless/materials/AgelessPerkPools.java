package com.jax.destiny2mc.ageless.materials;

import com.google.gson.JsonParser;
import com.jax.destiny2mc.marathon.MarathonWeapons;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The legacy stat calculators ask their own class for four perk sockets. The common mixin
 * delegates appended weapon IDs here, so the GUI, saved socket values and combat math agree.
 * These common definition assets belong in the matching client and server JAR.
 */
public final class AgelessPerkPools {
    private static final String PATH = "/assets/destiny2mc/perks/ageless_pools.json";
    private static final Map<String, int[][]> POOLS = readPools();

    private static Map<String, int[][]> readPools() {
        Map<String, int[][]> pools = new HashMap<>();
        try (var in = AgelessPerkPools.class.getResourceAsStream(PATH)) {
            if (in == null) throw new IllegalStateException("Missing " + PATH);
            var entries = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var entry : entries.entrySet()) {
                String wid = entry.getKey();
                var rows = entry.getValue().getAsJsonArray();
                if (rows.size() != 4) throw new IllegalArgumentException(wid + " requires four socket pools");
                int[][] table = new int[4][4];
                for (int socket = 0; socket < 4; socket++) {
                    var row = rows.get(socket).getAsJsonArray();
                    if (row.size() != 4) throw new IllegalArgumentException(wid + " requires four rolls per socket");
                    Set<Integer> seen = new HashSet<>();
                    for (int option = 0; option < 4; option++) {
                        int value = row.get(option).getAsInt();
                        int n = value - (socket + 1) * 100;
                        boolean validDestiny = n >= 1 && n <= 6;
                        boolean validMarathon = MarathonWeapons.isValidMarathonSocketRoll(socket, value);
                        if ((!validDestiny && !validMarathon) || !seen.add(value)) {
                            throw new IllegalArgumentException("Invalid or repeated roll " + value + " for " + wid);
                        }
                        table[socket][option] = value;
                    }
                }
                pools.put(wid, table);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot load common weapon perk pools", ex);
        }
        return Map.copyOf(pools);
    }

    public static int option(String id, int socket, int option) {
        int[][] pool = POOLS.get(id);
        if (pool == null) {
            if (MarathonWeapons.isMarathon(id)) {
                return switch (socket) {
                    case 0 -> 701 + option;
                    case 1 -> 711 + option;
                    case 2 -> 801 + option;
                    default -> 901 + option;
                };
            }
            return (socket + 1) * 100 + 1 + option;
        }
        return pool[socket][option];
    }
}
