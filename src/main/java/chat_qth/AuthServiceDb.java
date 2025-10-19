package chat_qth;

import chat_qth.dao.UsersDAO;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AuthServiceDb: xác thực và quản lý vai trò dựa hoàn toàn vào bảng users (role = ADMIN|TEACHER|STUDENT).
 * Không sử dụng bảng admins riêng. Mọi thông tin người dùng hiển thị từ users.
 */
public class AuthServiceDb {
    private final UsersDAO users = new UsersDAO();

    public boolean register(String username, String password) throws Exception {
        return register(username, password, AuthService.Role.STUDENT);
    }

    public boolean register(String username, String password, AuthService.Role role) throws Exception {
        if (username == null || username.isBlank() || password == null || password.length() < 4) return false;
        String hash = hash(password);
        String r = role == null ? AuthService.Role.STUDENT.name() : role.name();
        return users.createUser(username, hash, r);
    }

    public boolean login(String username, String password) throws Exception {
        AtomicReference<String> role = new AtomicReference<>();
        String stored = users.getPasswordHashAndRole(username, role);
        if (stored == null) return false;
        return stored.equals(hash(password));
    }

    public AuthService.Role getRole(String username) throws Exception {
        AtomicReference<String> role = new AtomicReference<>();
        String stored = users.getPasswordHashAndRole(username, role);
        if (stored == null) return null;
        try { return AuthService.Role.valueOf(role.get()); } catch (Exception e) { return AuthService.Role.STUDENT; }
    }

    public boolean setRole(String username, AuthService.Role newRole) throws Exception {
        if (newRole == null) return false;
        return users.updateRole(username, newRole.name());
    }

    public List<AuthService.UserRecord> getAllUsers() throws Exception {
        var list = new ArrayList<AuthService.UserRecord>();
        for (var r : users.listAll()) {
            AuthService.Role role;
            try { role = AuthService.Role.valueOf(r.role); } catch (Exception e) { role = AuthService.Role.STUDENT; }
            list.add(new AuthService.UserRecord(r.username, r.passwordHash, role));
        }
        return list;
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

