package chat_qth.dao;

import chat_qth.db.DB;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ParticipantsDAO {
    public void ensureSchema() throws Exception {
        String sql = """
            CREATE TABLE IF NOT EXISTS participants (
              id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
              ip VARCHAR(64) NOT NULL,
              port INT NOT NULL,
              username VARCHAR(50) NOT NULL,
              online TINYINT(1) NOT NULL DEFAULT 0,
              first_join TIMESTAMP NULL DEFAULT NULL,
              last_seen TIMESTAMP NULL DEFAULT NULL,
              UNIQUE KEY uk_grp_user (ip, port, username)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;
        try (var c = DB.get(); var st = c.createStatement()) {
            st.execute(sql);
        }
    }

    public void join(String ip, int port, String username) throws Exception {
        String sql = "INSERT INTO participants(ip,port,username,online,first_join,last_seen) VALUES (?,?,?,?,NOW(),NOW())\n" +
                "ON DUPLICATE KEY UPDATE online=VALUES(online), last_seen=VALUES(last_seen)";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            ps.setString(3, username);
            ps.setInt(4, 1);
            ps.executeUpdate();
        }
    }

    public void setOnline(String ip, int port, String username, boolean online) throws Exception {
        String sql = "UPDATE participants SET online=?, last_seen=NOW() WHERE ip=? AND port=? AND username=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setInt(1, online ? 1 : 0);
            ps.setString(2, ip);
            ps.setInt(3, port);
            ps.setString(4, username);
            ps.executeUpdate();
        }
    }

    // Auto-expire: set online=0 when last_seen is older than N seconds
    public void expireOffline(String ip, int port, int seconds) throws Exception {
        String sql = "UPDATE participants SET online=0 WHERE ip=? AND port=? AND (last_seen IS NULL OR last_seen < (NOW() - INTERVAL ? SECOND))";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            ps.setInt(3, seconds);
            ps.executeUpdate();
        }
    }

    public List<Row> listAll(String ip, int port) throws Exception {
        String sql = "SELECT username, online, last_seen FROM participants WHERE ip=? AND port=? ORDER BY username";
        List<Row> out = new ArrayList<>();
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new Row(rs.getString(1), rs.getInt(2) == 1, rs.getTimestamp(3)));
                }
            }
        }
        return out;
    }

    public int countTotal(String ip, int port) throws Exception {
        String sql = "SELECT COUNT(*) FROM participants WHERE ip=? AND port=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        }
        return 0;
    }

    public int countOnline(String ip, int port) throws Exception {
        String sql = "SELECT COUNT(*) FROM participants WHERE ip=? AND port=? AND online=1";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, ip);
            ps.setInt(2, port);
            try (var rs = ps.executeQuery()) { if (rs.next()) return rs.getInt(1); }
        }
        return 0;
    }

    public static class Row {
        public final String username;
        public final boolean online;
        public final Timestamp lastSeen;
        public Row(String u, boolean o, Timestamp t) { this.username=u; this.online=o; this.lastSeen=t; }
    }
}

