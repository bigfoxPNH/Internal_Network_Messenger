package chat_qth.dao;

import chat_qth.db.DB;

public class AdminsDAO {
    public void ensureAdmin(long userId, String username) throws Exception {
        String sql = "INSERT IGNORE INTO admins(user_id, username) VALUES (?, ?)";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setString(2, username);
            ps.executeUpdate();
        }
    }

    public void removeAdmin(long userId) throws Exception {
        String sql = "DELETE FROM admins WHERE user_id=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        }
    }

    public boolean isAdmin(long userId) throws Exception {
        String sql = "SELECT 1 FROM admins WHERE user_id=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (var rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}

