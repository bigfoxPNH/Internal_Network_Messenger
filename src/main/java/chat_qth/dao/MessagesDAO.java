package chat_qth.dao;

import chat_qth.db.DB;

import java.util.ArrayList;
import java.util.List;

public class MessagesDAO {
    public void ensureSchema() throws Exception {
        String sql = """
            CREATE TABLE IF NOT EXISTS messages (
              id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
              msg_id VARCHAR(64) NOT NULL,
              group_id BIGINT NOT NULL,
              sender_id BIGINT NULL,
              sender_name VARCHAR(100) NOT NULL,
              content TEXT NULL,
              recalled TINYINT(1) NOT NULL DEFAULT 0,
              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
              INDEX idx_group_created (group_id, created_at),
              UNIQUE KEY uk_group_msgid (group_id, msg_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;
        try (var c = DB.get(); var st = c.createStatement()) { st.execute(sql); }
    }

    public void addMessage(long groupId, String msgId, long senderId, String senderName, String content) throws Exception {
        String sql = "INSERT INTO messages(msg_id,group_id,sender_id,sender_name,content,recalled) VALUES (?,?,?,?,?,0)";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setString(1, msgId);
            ps.setLong(2, groupId);
            ps.setLong(3, senderId);
            ps.setString(4, senderName);
            ps.setString(5, content);
            ps.executeUpdate();
        }
    }

    public void recall(long groupId, String msgId) throws Exception {
        String sql = "UPDATE messages SET recalled=1, content=NULL WHERE group_id=? AND msg_id=?";
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setString(2, msgId);
            ps.executeUpdate();
        }
    }

    public List<Row> load(long groupId) throws Exception {
        String sql = "SELECT msg_id,sender_name,content,recalled,created_at FROM messages WHERE group_id=? ORDER BY created_at ASC";
        List<Row> out = new ArrayList<>();
        try (var c = DB.get(); var ps = c.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new Row(rs.getString(1), rs.getString(2), rs.getString(3), rs.getBoolean(4), rs.getTimestamp(5)));
                }
            }
        }
        return out;
    }

    public static class Row {
        public final String msgId;
        public final String senderName;
        public final String content;
        public final boolean recalled;
        public final java.sql.Timestamp createdAt;
        public Row(String id, String sn, String c, boolean r, java.sql.Timestamp t) { this.msgId=id; this.senderName=sn; this.content=c; this.recalled=r; this.createdAt=t; }
    }
}

