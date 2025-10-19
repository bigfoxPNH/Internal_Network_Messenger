package chat_qth;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Very simple auth service storing users in a local file under user.home.
 * Passwords are stored as SHA-256 hashes. This is for demo purposes only.
 * CSV format: username,passwordHash,role
 */
public class AuthService {
    private static final String STORE_FILE = System.getProperty("user.home") + File.separator + ".chat_qth_users.csv";
    private static final String DEFAULT_ADMIN_CODE = "admin123"; // can be overridden by env CHAT_QTH_ADMIN_CODE

    public enum Role { ADMIN, TEACHER, STUDENT }

    public static class UserRecord {
        public final String username;
        public final String passwordHash;
        public final Role role;
        public UserRecord(String u, String h, Role r) { this.username = u; this.passwordHash = h; this.role = r; }
    }

    private final Map<String, UserRecord> users = new HashMap<>();

    public AuthService() {
        load();
    }

    public static boolean isValidAdminCode(String code) {
        if (code == null || code.isBlank()) return false;
        String expected = System.getenv().getOrDefault("CHAT_QTH_ADMIN_CODE", DEFAULT_ADMIN_CODE);
        return code.equals(expected);
    }

    private void load() {
        File f = new File(STORE_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", 3);
                if (parts.length >= 2) {
                    Role role = Role.STUDENT;
                    if (parts.length == 3) {
                        try { role = Role.valueOf(parts[2]); } catch (Exception ignored) {}
                    }
                    users.put(parts[0], new UserRecord(parts[0], parts[1], role));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void save() {
        File f = new File(STORE_FILE);
        try {
            if (!f.getParentFile().exists()) f.getParentFile().mkdirs();
        } catch (Exception ignored) {}
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(f, StandardCharsets.UTF_8, false))) {
            for (UserRecord ur : users.values()) {
                bw.write(ur.username + "," + ur.passwordHash + "," + ur.role.name());
                bw.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized boolean register(String username, String password) {
        return register(username, password, Role.STUDENT);
    }

    public synchronized boolean register(String username, String password, Role role) {
        if (username == null || username.isBlank() || password == null || password.length() < 4) return false;
        if (users.containsKey(username)) return false;
        String hash = hash(password);
        users.put(username, new UserRecord(username, hash, role == null ? Role.STUDENT : role));
        save();
        return true;
    }

    public synchronized boolean login(String username, String password) {
        UserRecord ur = users.get(username);
        if (ur == null) return false;
        String hash = hash(password);
        return ur.passwordHash.equals(hash);
    }

    public synchronized Role getRole(String username) {
        UserRecord ur = users.get(username);
        return ur == null ? null : ur.role;
    }

    public synchronized boolean setRole(String username, Role newRole) {
        UserRecord ur = users.get(username);
        if (ur == null || newRole == null) return false;
        users.put(username, new UserRecord(username, ur.passwordHash, newRole));
        save();
        return true;
    }

    public synchronized java.util.List<UserRecord> getAllUsers() {
        return new java.util.ArrayList<>(users.values());
    }

    private static String hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}

