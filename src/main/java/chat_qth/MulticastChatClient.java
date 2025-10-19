package chat_qth;


import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Consumer;
import java.util.zip.CRC32;

public class MulticastChatClient {
    public static final int MAX_FILE_SIZE = 100 * 1024 * 1024; // 100MB
    private static final int CHUNK_SIZE = 6000; // bytes per chunk before base64
    private static final int PACING_MS = 5; // ms to wait between sending chunks

    private final String username;
    private final String role; // ADMIN|TEACHER|STUDENT
    private final InetAddress group;
    private final int port;
    private final boolean isLeader;

    private MulticastSocket socket;
    private Thread recvThread;
    private volatile boolean running = false;

    private final Set<String> participants = new CopyOnWriteArraySet<>();
    private final Map<String, String> rolesByUser = new java.util.concurrent.ConcurrentHashMap<>(); // username -> role
    private final Map<String, Long> joinTimes = new java.util.concurrent.ConcurrentHashMap<>(); // username -> epoch millis
    public interface MessageListener { void onMessage(String id, String sender, String text); }

    private Consumer<String> onSystem;
    private Consumer<String> onMessage;
    private MessageListener onMessageMeta;
    private java.util.function.Consumer<String> onRecall;
    private Consumer<List<String>> onParticipants;
    private java.util.function.IntConsumer onSendProgress;
    private java.util.function.IntConsumer onRecvProgress;
    // presence callbacks
    private java.util.function.Consumer<String> onUserJoin;
    private java.util.function.Consumer<String> onUserLeave;

    // File receive state
    private static class RecvFile {
        final String name;
        final long size;
        final int chunks;
        final long checksum;
        final SortedMap<Integer, byte[]> parts = new TreeMap<>();
        RecvFile(String name, long size, int chunks, long checksum) {
            this.name = name; this.size = size; this.chunks = chunks; this.checksum = checksum;
        }
    }
    private final Map<String, RecvFile> recvFiles = new HashMap<>(); // key: sender|name

    public MulticastChatClient(String username, String role, String ip, int port, boolean isLeader) throws IOException {
        this.username = username;
        this.role = role;
        this.group = InetAddress.getByName(ip);
        this.port = port;
        this.isLeader = isLeader;
    }


    public String getRoleOf(String username) { return rolesByUser.get(username); }

    public void setOnSystem(Consumer<String> c) { this.onSystem = c; }
    public void setOnMessage(Consumer<String> c) { this.onMessage = c; }
    public void setOnMessageMeta(MessageListener l) { this.onMessageMeta = l; }
    public void setOnRecall(java.util.function.Consumer<String> c) { this.onRecall = c; }
    public void setOnParticipants(Consumer<List<String>> c) { this.onParticipants = c; }
    public void setOnUserJoin(java.util.function.Consumer<String> c) { this.onUserJoin = c; }
    public void setOnUserLeave(java.util.function.Consumer<String> c) { this.onUserLeave = c; }

    public void setOnSendProgress(java.util.function.IntConsumer c) { this.onSendProgress = c; }
    public void setOnRecvProgress(java.util.function.IntConsumer c) { this.onRecvProgress = c; }

    public void start() throws IOException {
        socket = new MulticastSocket(port);
        socket.setReuseAddress(true);
        socket.joinGroup(new InetSocketAddress(group, port), NetworkInterface.getByInetAddress(InetAddress.getLocalHost()));
        running = true;
        recvThread = new Thread(this::recvLoop, "mc-recv");
        recvThread.start();
        sendRaw("JOIN|" + username + "|" + role);
    }

    public void stop() {
        running = false;
        try {
            sendRaw("LEAVE|" + username);
        } catch (Exception ignored) {}
        if (socket != null) {
            try { socket.leaveGroup(new InetSocketAddress(group, port), NetworkInterface.getByInetAddress(InetAddress.getLocalHost())); } catch (Exception ignored) {}
            socket.close();
        }
    }

    private void recvLoop() {
        byte[] buf = new byte[8192];
        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
        while (running) {
            try {
                socket.receive(pkt);
                String s = new String(pkt.getData(), pkt.getOffset(), pkt.getLength(), StandardCharsets.UTF_8);
                handle(s);
            } catch (IOException e) {
                if (running && onSystem != null) onSystem.accept("Lỗi nhận gói tin: " + e.getMessage());
            }
        }
    }

    private void handle(String s) {
        if (s.startsWith("JOIN|")) {
            // JOIN|username|role
            String[] parts = s.split("\\|", 3);
            if (parts.length >= 3) {
                String u = parts[1];
                String r = parts[2];
                participants.add(u);
                rolesByUser.put(u, r);
                joinTimes.put(u, System.currentTimeMillis());
                fireParticipants();
                if (onUserJoin != null) try { onUserJoin.accept(u); } catch (Exception ignored) {}
                if (onSystem != null) onSystem.accept(u + " đã tham gia nhóm." + " [" + r + "]");
            }
        } else if (s.startsWith("LEAVE|")) {
            String u = s.substring(6);
            joinTimes.remove(u);
            participants.remove(u);
            rolesByUser.remove(u);
            fireParticipants();
            if (onUserLeave != null) try { onUserLeave.accept(u); } catch (Exception ignored) {}
            if (onSystem != null) onSystem.accept(u + " đã rời nhóm.");
        } else if (s.startsWith("MSGID|")) {
            // MSGID|id|username|text
            String[] parts = s.split("\\|", 4);
            if (parts.length == 4) {
                String id = parts[1];
                String u = parts[2];
                String msg = parts[3];
                if (onMessageMeta != null) onMessageMeta.onMessage(id, u, msg);
                if (onMessage != null) onMessage.accept("[" + u + "] " + msg);
            }
        } else if (s.startsWith("MSG|")) {
            // legacy format
            String payload = s.substring(4);
            int p = payload.indexOf('|');
            if (p > 0) {
                String u = payload.substring(0, p);
                String msg = payload.substring(p + 1);
                if (onMessage != null) onMessage.accept("[" + u + "] " + msg);
            }
        } else if (s.startsWith("KICK|")) {
            String target = s.substring(5);
            if (target.equals(username)) {
                if (onSystem != null) onSystem.accept("Bạn đã bị trưởng nhóm mời rời nhóm.");
                stop();
            }
        } else if (s.startsWith("FILEMETA|")) {
            // FILEMETA|sender|name|size|chunks|checksum
            String[] parts = s.split("\\|", 6);
            if (parts.length >= 6) {
                String sender = parts[1];
                String name = parts[2];
                long size = parseLong(parts[3]);
                int chunks = (int) parseLong(parts[4]);
                long checksum = parseLong(parts[5]);
                if (size <= MAX_FILE_SIZE) {
                    recvFiles.put(sender + "|" + name, new RecvFile(name, size, chunks, checksum));
                    if (onSystem != null) onSystem.accept(sender + " gửi tệp: " + name + " (" + size + " bytes)");
                }
            }
        } else if (s.startsWith("ROLE|")) {
            // ROLE|username|role
            String[] parts = s.split("\\|", 3);
            if (parts.length == 3) {
                String u = parts[1];
                String r = parts[2];
                rolesByUser.put(u, r);
                if (onSystem != null) onSystem.accept("Cập nhật quyền: " + u + " -> " + r);
                fireParticipants();
            }
        } else if (s.startsWith("RECALL|")) {
            // RECALL|id|username
            String[] parts = s.split("\\|", 3);
            if (parts.length == 3) {
                String id = parts[1];
                if (onRecall != null) try { onRecall.accept(id); } catch (Exception ignored) {}
            }
        } else if (s.startsWith("WHO|")) {
            // respond alive
            try { sendRaw("ALIVE|" + username); } catch (IOException ignored) {}
        } else if (s.startsWith("FILECHUNK|")) {
            // FILECHUNK|sender|name|index|base64
            int first = s.indexOf('|');
            int second = s.indexOf('|', first + 1);
            int third = s.indexOf('|', second + 1);
            int fourth = s.indexOf('|', third + 1);
            if (first>=0 && second>first && third>second && fourth>third) {
                String sender = s.substring(first+1, second);
                String name = s.substring(second+1, third);
                int idx = (int) parseLong(s.substring(third+1, fourth));
                String b64 = s.substring(fourth+1);
                RecvFile rf = recvFiles.get(sender + "|" + name);
                if (rf != null) {
                    byte[] data = Base64.getDecoder().decode(b64);
                    rf.parts.put(idx, data);
                    // progress update
                    if (onRecvProgress != null && rf.chunks > 0) {
                        int percent = (rf.parts.size() * 100) / rf.chunks;
                        try { onRecvProgress.accept(percent); } catch (Exception ignored) {}
                    }
                    if (rf.parts.size() == rf.chunks) {
                        // assemble, verify, and write
                        CRC32 crc = new CRC32();
                        File outDir = new File(System.getProperty("user.home"), ".chat_qth_downloads");
                        if (!outDir.exists()) outDir.mkdirs();
                        File out = new File(outDir, name);
                        if (out.exists()) {
                            int choice = javax.swing.JOptionPane.showConfirmDialog(null, "Tệp đã tồn tại: " + out.getName() + "\nGhi đè?\nChọn No để lưu tên khác.", "Tệp tồn tại", javax.swing.JOptionPane.YES_NO_OPTION);
                            if (choice != javax.swing.JOptionPane.YES_OPTION) {
                                // auto-rename
                                String base = name;
                                String ext = "";
                                int dot = name.lastIndexOf('.');
                                if (dot > 0) { base = name.substring(0, dot); ext = name.substring(dot); }
                                int n = 1;
                                do {
                                    out = new File(outDir, base + " (" + n + ")" + ext);
                                    n++;
                                } while (out.exists());
                            }
                        }
                        try (FileOutputStream fos = new FileOutputStream(out)) {
                            for (int i = 0; i < rf.chunks; i++) {
                                byte[] chunk = rf.parts.get(i);
                                fos.write(chunk);
                                crc.update(chunk);
                            }
                        } catch (IOException e) {
                            if (onSystem != null) onSystem.accept("Lưu tệp lỗi: " + e.getMessage());
                        }
                        recvFiles.remove(sender + "|" + name);
                        // reset progress
                        if (onRecvProgress != null) { try { onRecvProgress.accept(100); } catch (Exception ignored) {} }
                        if (crc.getValue() == rf.checksum) {
                            if (onSystem != null) onSystem.accept("Đã nhận tệp: " + out.getAbsolutePath());
                        } else {
                            if (onSystem != null) onSystem.accept("Lỗi kiểm tra tệp: " + name);
                            out.delete();
                        }
                    }
                }
            }
        }
    }

    private long parseLong(String s) {
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return -1; }
    }

    private void fireParticipants() {
        if (onParticipants != null) onParticipants.accept(new ArrayList<>(participants));
    }

    public void sendMessage(String msg) throws IOException {
        // Chỉ gửi gói tin, không tự hiển thị cục bộ để tránh trùng lặp.
        // UI sẽ nhận lại gói tin qua recvLoop -> handle("MSGID|...") và hiển thị 1 lần.
        String id = java.util.UUID.randomUUID().toString();
        sendRaw("MSGID|" + id + "|" + username + "|" + msg);
    }

    public void recall(String id) throws IOException {
        sendRaw("RECALL|" + id + "|" + username);
    }

    public void kick(String target) throws IOException {
        if (!isLeader) throw new IllegalStateException("Chỉ trưởng nhóm mới có quyền");
        sendRaw("KICK|" + target);
    }

    public void sendFile(File f) throws IOException {
        if (f.length() > MAX_FILE_SIZE) throw new IOException("File quá lớn");
        String name = f.getName();
        int chunks = (int) ((f.length() + CHUNK_SIZE - 1) / CHUNK_SIZE);
        long checksum = calcChecksum(f);
        sendRaw("FILEMETA|" + username + "|" + name + "|" + f.length() + "|" + chunks + "|" + checksum);
        if (onSendProgress != null) { try { onSendProgress.accept(0); } catch (Exception ignored) {} }
        try (InputStream is = new BufferedInputStream(new FileInputStream(f))) {
            byte[] buf = new byte[CHUNK_SIZE];
            int idx = 0;
            int r;
            while ((r = is.read(buf)) != -1) {
                byte[] slice = (r == buf.length) ? buf : java.util.Arrays.copyOf(buf, r);
                String b64 = Base64.getEncoder().encodeToString(slice);
                sendRaw("FILECHUNK|" + username + "|" + name + "|" + idx + "|" + b64);
                idx++;
                if (onSendProgress != null && chunks > 0) {
                    int percent = Math.min(100, (idx * 100) / chunks);
                    try { onSendProgress.accept(percent); } catch (Exception ignored) {}
                }
                try { Thread.sleep(PACING_MS); } catch (InterruptedException ignored) {}
            }
        }
        if (onSendProgress != null) { try { onSendProgress.accept(100); } catch (Exception ignored) {} }
    }

    private long calcChecksum(File f) throws IOException {
        CRC32 crc = new CRC32();
        try (InputStream is = new BufferedInputStream(new FileInputStream(f))) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) {
                crc.update(buf, 0, r);
            }
        }
        return crc.getValue();
    }

    private void sendRaw(String s) throws IOException {
        byte[] data = s.getBytes(StandardCharsets.UTF_8);
        DatagramPacket pkt = new DatagramPacket(data, data.length, group, port);
        socket.send(pkt);
    }

    public void broadcastRole(String username, String role) throws IOException {
        sendRaw("ROLE|" + username + "|" + role);
    }

    public Long getJoinTimeMillis(String username) { return joinTimes.get(username); }

    public String groupId() { return group.getHostAddress() + "_" + port; }
}

