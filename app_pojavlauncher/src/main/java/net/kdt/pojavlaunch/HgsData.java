package net.kdt.pojavlaunch;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Read Minecraft saves and saved servers for the Bedrock-style home sections. */
public final class HgsData {
    public static final class SaveEntry {
        public final String folder;
        public final String name;
        public final long modified;

        public SaveEntry(String folder, String name, long modified) {
            this.folder = folder;
            this.name = name;
            this.modified = modified;
        }
    }

    public static final class ServerEntry {
        public final String name;
        public final String ip;

        public ServerEntry(String name, String ip) {
            this.name = name;
            this.ip = ip;
        }
    }

    private HgsData() {
    }

    public static List<SaveEntry> listSaves(File gameDir) {
        List<SaveEntry> entries = new ArrayList<>();
        File savesDir = new File(gameDir, "saves");
        File[] dirs = savesDir.listFiles();
        if (dirs == null) return entries;
        for (File dir : dirs) {
            if (!dir.isDirectory()) continue;
            File levelDat = new File(dir, "level.dat");
            if (!levelDat.isFile()) continue;
            String name = dir.getName();
            try {
                Map<?, ?> root = readNbtFile(levelDat);
                Object dataObj = root.get("Data");
                if (dataObj instanceof Map) {
                    Map<?, ?> data = (Map<?, ?>) dataObj;
                    Object levelName = data.get("LevelName");
                    if (levelName instanceof String && !((String) levelName).trim().isEmpty()) {
                        name = (String) levelName;
                    }
                }
            } catch (Throwable ignored) {
            }
            entries.add(new SaveEntry(dir.getName(), name, dir.lastModified()));
        }
        Collections.sort(entries, new Comparator<SaveEntry>() {
            @Override
            public int compare(SaveEntry a, SaveEntry b) {
                return Long.compare(b.modified, a.modified);
            }
        });
        return entries;
    }

    public static List<ServerEntry> listServers(File gameDir) {
        List<ServerEntry> entries = new ArrayList<>();
        File serversDat = new File(gameDir, "servers.dat");
        if (serversDat.isFile()) {
            try {
                Map<?, ?> root = readNbtFile(serversDat);
                Object listObj = root.get("servers");
                Object items = null;
                if (listObj instanceof List) {
                    items = listObj;
                } else if (listObj instanceof NbtList) {
                    items = ((NbtList) listObj).values;
                }
                if (items instanceof List) {
                    List<?> servers = (List<?>) items;
                    for (Object item : servers) {
                        if (!(item instanceof Map)) continue;
                        Map<?, ?> server = (Map<?, ?>) item;
                        Object nameObj = server.get("name");
                        Object ipObj = server.get("ip");
                        String name = nameObj instanceof String ? (String) nameObj : "";
                        String ip = ipObj instanceof String ? (String) ipObj : "";
                        if (!ip.trim().isEmpty()) entries.add(new ServerEntry(name.trim().isEmpty() ? ip : name, ip));
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (entries.isEmpty()) {
            entries.add(new ServerEntry("哈蟹岛", "land.hgspace.work"));
        }
        return entries;
    }

    private static final class NbtList {
        final int elementType;
        final List<Object> values;

        NbtList(int elementType, List<Object> values) {
            this.elementType = elementType;
            this.values = values;
        }
    }

    private static Map<?, ?> readNbtFile(File file) throws IOException {
        try (InputStream raw = new BufferedInputStream(new FileInputStream(file))) {
            raw.mark(2);
            int b0 = raw.read();
            int b1 = raw.read();
            raw.reset();
            InputStream input = (b0 == 0x1f && b1 == 0x8b) ? new GZIPInputStream(raw) : raw;
            try (DataInputStream in = new DataInputStream(input)) {
                int rootType = in.readUnsignedByte();
                if (rootType != 10) throw new IOException("NBT root is not a compound");
                readUtf(in);
                Object root = readPayload(in, rootType);
                if (root instanceof Map) return (Map<?, ?>) root;
                return new LinkedHashMap<>();
            }
        }
    }

    private static String readUtf(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static Object readPayload(DataInputStream in, int type) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: {
                int n = in.readInt();
                byte[] data = new byte[n];
                in.readFully(data);
                return data;
            }
            case 8: return readUtf(in);
            case 9: {
                int elementType = in.readUnsignedByte();
                int n = in.readInt();
                List<Object> list = new ArrayList<>(Math.max(0, n));
                for (int i = 0; i < n; i++) list.add(readPayload(in, elementType));
                return new NbtList(elementType, list);
            }
            case 10: {
                Map<String, Object> map = new LinkedHashMap<>();
                while (true) {
                    int tag = in.readUnsignedByte();
                    if (tag == 0) break;
                    String name = readUtf(in);
                    map.put(name, readPayload(in, tag));
                }
                return map;
            }
            case 11: {
                int n = in.readInt();
                int[] values = new int[Math.max(0, n)];
                for (int i = 0; i < values.length; i++) values[i] = in.readInt();
                return values;
            }
            case 12: {
                int n = in.readInt();
                long[] values = new long[Math.max(0, n)];
                for (int i = 0; i < values.length; i++) values[i] = in.readLong();
                return values;
            }
            default:
                throw new IOException("Unsupported NBT tag " + type);
        }
    }
}
