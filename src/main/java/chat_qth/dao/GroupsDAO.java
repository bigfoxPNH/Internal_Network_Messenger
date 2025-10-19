package chat_qth.dao;

import chat_qth.db.DB;

import java.sql.SQLIntegrityConstraintViolationException;

public class GroupsDAO {
    public boolean add(String name, String ip, int port) throws Exception {
        String sql = "INSERT INTO chat_groups(name, ip, port) VALUES (?,?,?)";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, ip);
            ps.setInt(3, port);
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException dup) {
            return false; // trùng name hoặc ip:port (unique constraints)
        }
    }

    public boolean nameExists(String name) throws Exception {
        String sql = "SELECT 1 FROM chat_groups WHERE name=? LIMIT 1";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            try (var rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean ipPortExists(String ip, int port) throws Exception {
        String sql = "SELECT 1 FROM chat_groups WHERE ip=? AND port=? LIMIT 1";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public Long getIdByIpPort(String ip, int port) throws Exception {
        String sql = "SELECT id FROM chat_groups WHERE ip=? AND port=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) { if (rs.next()) return rs.getLong(1); }
        }
        return null;
    }

    public String getNameByIpPort(String ip, int port) throws Exception {
        String sql = "SELECT name FROM chat_groups WHERE ip=? AND port=? LIMIT 1";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) { if (rs.next()) return rs.getString(1); }
        }
        return null;
    }
}

