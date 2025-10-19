package chat_qth.dao;

import chat_qth.db.DB;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class UsersDAO {
    public boolean createUser(String username, String passwordHash, String role) throws Exception {
        String sql = "INSERT INTO users(username,password_hash,role) VALUES (?,?,?)";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, role);
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException dup) {
            return false; // trùng username
        }
    }

    public String getPasswordHashAndRole(String username, AtomicReference<String> outRole) throws Exception {
        String sql = "SELECT password_hash, role FROM users WHERE username=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    if (outRole != null) outRole.set(rs.getString(2));
                    return rs.getString(1);
                }
            }
        }
        return null;
    }

    public boolean updateRole(String username, String role) throws Exception {
        String sql = "UPDATE users SET role=? WHERE username=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        }
    }

    public Long getUserId(String username) throws Exception {
        String sql = "SELECT id FROM users WHERE username=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return null;
    }

    public List<UserRow> listAll() throws Exception {
        String sql = "SELECT username,password_hash,role FROM users ORDER BY username";
        List<UserRow> out = new ArrayList<>();
        try (var c = DB.get(); var ps = c.prepareStatement(sql); var rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new UserRow(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
        }
        return out;
    }

    public static class UserRow {
        public final String username;
        public final String passwordHash;
        public final String role;
        public UserRow(String u, String p, String r) { this.username=u; this.passwordHash=p; this.role=r; }
    }
}

