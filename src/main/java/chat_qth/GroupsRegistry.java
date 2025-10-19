package chat_qth;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Local registry of groups: name, ip, port. Stored at user.home/.chat_qth_groups.csv
 * This is a simple local store to enforce unique name and unique (ip,port) and to
 * allow validating a group exists before joining.
 */
public class GroupsRegistry {
    private static final String STORE = System.getProperty("user.home") + File.separator + ".chat_qth_groups.csv";

    public static class GroupRec {
        public final String name;
        public final String ip;
        public final int port;
        public GroupRec(String n, String i, int p) { this.name = n; this.ip = i; this.port = p; }
    }

    private final Map<String, GroupRec> byName = new HashMap<>();
    private final Map<String, GroupRec> byKey = new HashMap<>(); // ip:port -> rec

    public GroupsRegistry() { load(); }

    private String key(String ip, int port) { return ip + ":" + port; }

    public synchronized void load() {
        byName.clear();
        byKey.clear();
        File f = new File(STORE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", 3);
                if (parts.length == 3) {
                    String name = parts[0];
                    String ip = parts[1];
                    int port;
                    try { port = Integer.parseInt(parts[2]); } catch (NumberFormatException e) { continue; }
                    GroupRec gr = new GroupRec(name, ip, port);
                    byName.put(name, gr);
                    byKey.put(key(ip, port), gr);
                }
            }
        } catch (IOException ignored) {}
    }

    private synchronized void save() {
        File f = new File(STORE);
        try {
            if (!f.getParentFile().exists()) f.getParentFile().mkdirs();
        } catch (Exception ignored) {}
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, false), StandardCharsets.UTF_8))) {
            for (GroupRec gr : byName.values()) {
                bw.write(gr.name + "," + gr.ip + "," + gr.port);
                bw.newLine();
            }
        } catch (IOException ignored) {}
    }

    public synchronized boolean nameExists(String name) { return byName.containsKey(name); }
    public synchronized boolean ipPortExists(String ip, int port) { return byKey.containsKey(key(ip, port)); }

    public synchronized boolean add(String name, String ip, int port) {
        if (name == null || name.isBlank()) return false;
        if (nameExists(name) || ipPortExists(ip, port)) return false;
        GroupRec gr = new GroupRec(name.trim(), ip, port);
        byName.put(gr.name, gr);
        byKey.put(key(ip, port), gr);
        save();
        return true;
    }

    public synchronized GroupRec findByIpPort(String ip, int port) { return byKey.get(key(ip, port)); }
    public synchronized GroupRec findByName(String name) { return byName.get(name); }

    public synchronized List<GroupRec> all() { return new ArrayList<>(byName.values()); }

    public synchronized void clearAll() {
        byName.clear();
        byKey.clear();
        File f = new File(STORE);
        if (f.exists()) {
            try { f.delete(); } catch (Exception ignored) {}
        }
    }
}

