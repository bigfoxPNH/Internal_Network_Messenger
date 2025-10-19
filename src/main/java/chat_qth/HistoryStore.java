package chat_qth;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HistoryStore {
    public static class MessageEntry {
        public final String id;
        public final String sender;
        public String text;
        public boolean recalled;
        public MessageEntry(String id, String sender, String text, boolean recalled) {
            this.id = id; this.sender = sender; this.text = text; this.recalled = recalled;
        }
    }

    private static final Map<String, List<MessageEntry>> map = new ConcurrentHashMap<>();
    private static final String BASE_DIR = System.getProperty("user.home") + File.separator + ".chat_qth_history";

    private static String fileNameFor(String groupId) {
        String safe = groupId.replaceAll("[^A-Za-z0-9._-]", "_");
        return BASE_DIR + File.separator + safe + ".log";
    }

    public static synchronized List<MessageEntry> getEntries(String groupId) {
        return map.computeIfAbsent(groupId, k -> loadFromDisk(k));
    }

    private static List<MessageEntry> loadFromDisk(String groupId) {
        List<MessageEntry> list = Collections.synchronizedList(new ArrayList<>());
        File f = new File(fileNameFor(groupId));
        if (!f.exists()) return list;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            Map<String, MessageEntry> byId = new HashMap<>();
            while ((line = br.readLine()) != null) {
                if (line.startsWith("MSG\t")) {
                    String[] p = line.split("\t", 4);
                    if (p.length == 4) {
                        MessageEntry me = new MessageEntry(p[1], p[2], p[3], false);
                        byId.put(me.id, me);
                        list.add(me);
                    }
                } else if (line.startsWith("RECALL\t")) {
                    String[] p = line.split("\t", 2);
                    if (p.length == 2) {
                        MessageEntry me = byId.get(p[1]);
                        if (me != null) me.recalled = true;
                    }
                } else {
                    // legacy plain line, show as system line
                    list.add(new MessageEntry(UUID.randomUUID().toString(), "SYSTEM", line, false));
                }
            }
        } catch (IOException ignored) {}
        return list;
    }

    public static synchronized void addMessage(String groupId, String id, String sender, String text) {
        List<MessageEntry> list = getEntries(groupId);
        MessageEntry me = new MessageEntry(id, sender, text, false);
        list.add(me);
        appendLine(groupId, "MSG\t" + id + "\t" + sender + "\t" + text);
    }

    public static synchronized void markRecalled(String groupId, String id) {
        List<MessageEntry> list = getEntries(groupId);
        for (MessageEntry me : list) {
            if (me.id.equals(id)) { me.recalled = true; break; }
        }
        appendLine(groupId, "RECALL\t" + id);
    }

    private static void appendLine(String groupId, String line) {
        File f = new File(fileNameFor(groupId));
        try {
            File dir = new File(BASE_DIR);
            if (!dir.exists()) dir.mkdirs();
            try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, true), StandardCharsets.UTF_8))) {
                bw.write(line);
                bw.newLine();
            }
        } catch (IOException ignored) {}
    }

    public static void clearAll() {
        map.clear();
        File dir = new File(BASE_DIR);
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    try { f.delete(); } catch (Exception ignored) {}
                }
            }
            try { dir.delete(); } catch (Exception ignored) {}
        }
    }
}

