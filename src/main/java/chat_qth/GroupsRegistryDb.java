package chat_qth;

import chat_qth.dao.GroupsDAO;

import java.util.ArrayList;
import java.util.List;

/**
 * DB-backed Groups registry using table chat_groups.
 * API gần giống GroupsRegistry cũ để thay thế dễ dàng.
 */
public class GroupsRegistryDb {
    public static class GroupRec {
        public final String name;
        public final String ip;
        public final int port;
        public GroupRec(String n, String i, int p) { this.name=n; this.ip=i; this.port=p; }
    }

    private final GroupsDAO dao = new GroupsDAO();

    public boolean nameExists(String name) {
        try { return dao.nameExists(name); } catch (Exception e) { return false; }
    }
    public boolean ipPortExists(String ip, int port) {
        try { return dao.ipPortExists(ip, port); } catch (Exception e) { return false; }
    }
    public boolean add(String name, String ip, int port) {
        try { return dao.add(name, ip, port); } catch (Exception e) { return false; }
    }
    public GroupRec findByIpPort(String ip, int port) {
        try {
            Long id = dao.getIdByIpPort(ip, port);
            if (id == null) return null;
            // We don't fetch name here; for UI we only need existence
            return new GroupRec(null, ip, port);
        } catch (Exception e) {
            return null;
        }
    }
    public List<GroupRec> all() {
        // Optional: could implement SELECT *; not needed now
        return new ArrayList<>();
    }
}

