package chat_qth.db;

public class TestDB {
    public static void main(String[] args) throws Exception {
        try (var conn = DB.get()) {
            System.out.println("Connected: " + !conn.isClosed());
            try (var st = conn.createStatement(); var rs = st.executeQuery("SELECT DATABASE()")) {
                if (rs.next()) System.out.println("Database= " + rs.getString(1));
            }
        }
    }
}

