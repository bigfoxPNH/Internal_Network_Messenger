package chat_qth.persist;

import chat_qth.dao.GroupsDAO;
import chat_qth.dao.MessagesDAO;
import chat_qth.dao.UsersDAO;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper to persist and load chat history from MySQL for a given (ip,port) and user.
 */
public class ChatPersistence {
    private final String ip;
    private final int port;
    private final String currentUser;

    private final GroupsDAO groupsDAO = new GroupsDAO();
    private final UsersDAO usersDAO = new UsersDAO();
    private final MessagesDAO messagesDAO = new MessagesDAO();

    private Long groupId; // DB id for chat_groups row
    private Long userId;  // DB id for current user

    public static class Entry {
        public final String id;
        public final String sender;
        public final String text; // null when recalled
        public final boolean recalled;
        public final java.sql.Timestamp createdAt;
        public Entry(String id, String sender, String text, boolean recalled, java.sql.Timestamp createdAt) {
            this.id=id; this.sender=sender; this.text=text; this.recalled=recalled; this.createdAt=createdAt;
        }
    }

    public ChatPersistence(String ip, int port, String currentUser) {
        this.ip = ip;
        this.port = port;
        this.currentUser = currentUser;
    }

    public void resolveIds() throws Exception {
        if (groupId == null) groupId = groupsDAO.getIdByIpPort(ip, port);
        if (userId == null && currentUser != null) userId = usersDAO.getUserId(currentUser);
    }

    public List<Entry> loadHistory() throws Exception {
        resolveIds();
        List<Entry> out = new ArrayList<>();
        if (groupId == null) return out; // group chưa đăng ký trong DB
        for (var r : messagesDAO.load(groupId)) {
            out.add(new Entry(r.msgId, r.senderName, r.content, r.recalled, r.createdAt));
        }
        return out;
    }

    public List<Entry> loadHistoryForUser(String username) throws Exception {
        List<Entry> all = loadHistory();
        List<Entry> mine = new ArrayList<>();
        for (Entry e : all) if (username != null && username.equals(e.sender)) mine.add(e);
        return mine;
    }

    public void addMessage(String msgId, String senderName, String content) throws Exception {
        resolveIds();
        if (groupId == null || userId == null) return;
        messagesDAO.addMessage(groupId, msgId, userId, senderName, content);
    }

    public void recall(String msgId) throws Exception {
        resolveIds();
        if (groupId == null) return;
        messagesDAO.recall(groupId, msgId);
    }
}

