package com.devin.ytradio.client;

import java.util.ArrayList;
import java.util.List;

import com.devin.ytradio.config.ModConfig;

public class Station {
    public final String name;
    public final String url;

    public Station(String name, String url) {
        this.name = name;
        this.url = url;
    }

    /** Parses the configured stations (each entry is "Name|URL"). */
    public static List<Station> parseAll() {
        List<Station> list = new ArrayList<Station>();
        if (ModConfig.stations != null) {
            for (String entry : ModConfig.stations) {
                if (entry == null) {
                    continue;
                }
                String trimmed = entry.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                int sep = trimmed.indexOf('|');
                if (sep > 0 && sep < trimmed.length() - 1) {
                    String name = trimmed.substring(0, sep).trim();
                    String url = trimmed.substring(sep + 1).trim();
                    list.add(new Station(name, url));
                } else {
                    list.add(new Station(trimmed, trimmed));
                }
            }
        }
        return list;
    }

    public static Station getDefault() {
        List<Station> list = parseAll();
        if (list.isEmpty()) {
            return null;
        }
        int idx = ModConfig.defaultStation;
        if (idx < 0 || idx >= list.size()) {
            idx = 0;
        }
        return list.get(idx);
    }
}
