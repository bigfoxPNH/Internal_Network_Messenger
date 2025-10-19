package chat_qth;

import chat_qth.persist.ChatPersistence;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class MyMessagesDialog extends JDialog {
    private final String groupId;
    private final String currentUser;
    private final MulticastChatClient client;
    private final ChatPersistence persist;
    private JTable table;
    private DefaultTableModel model;
    private JButton recallBtn;
    private JButton closeBtn;

    public MyMessagesDialog(Frame owner, String groupId, String currentUser, MulticastChatClient client, ChatPersistence persist) {
        super(owner, "Tin nhắn của tôi", true);
        this.groupId = groupId;
        this.currentUser = currentUser;
        this.client = client;
        this.persist = persist;
        initUI();
        setSize(640, 420);
        setLocationRelativeTo(owner);
    }

    private void initUI() {
        model = new DefaultTableModel(new Object[]{"Chọn", "Thời gian", "Nội dung", "Trạng thái", "ID"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return col == 0; }
            @Override public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Boolean.class;
                return String.class;
            }
        };
        table = new JTable(model);
        // Ẩn cột ID
        table.getColumnModel().getColumn(4).setMinWidth(0);
        table.getColumnModel().getColumn(4).setMaxWidth(0);
        table.getColumnModel().getColumn(4).setPreferredWidth(0);
        // Set độ rộng cột thời gian
        table.getColumnModel().getColumn(1).setPreferredWidth(140);

        loadData();

        recallBtn = new JButton("Recall (Thu hồi)");
        closeBtn = new JButton("Đóng");

        recallBtn.addActionListener(_ -> doRecall());
        closeBtn.addActionListener(_ -> dispose());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(recallBtn);
        btns.add(closeBtn);

        getContentPane().setLayout(new BorderLayout(8,8));
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(btns, BorderLayout.SOUTH);
    }

    private void loadData() {
        model.setRowCount(0);
        try {
            List<ChatPersistence.Entry> entries = persist.loadHistoryForUser(currentUser);
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            for (ChatPersistence.Entry e : entries) {
                String status = e.recalled ? "Đã thu hồi" : "Bình thường";
                String preview = e.recalled || e.text == null ? "(Tin nhắn đã bị thu hồi)" : e.text;
                String ts = e.createdAt != null ? fmt.format(e.createdAt) : "";
                model.addRow(new Object[]{false, ts, preview, status, e.id});
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Không tải được dữ liệu: " + ex.getMessage(), "My Messages", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doRecall() {
        int rows = model.getRowCount();
        int count = 0;
        for (int i = 0; i < rows; i++) {
            Boolean sel = (Boolean) model.getValueAt(i, 0);
            if (sel == null || !sel) continue;
            String id = String.valueOf(model.getValueAt(i, 4)); // cột 4 là ID (đang ẩn)
            String status = String.valueOf(model.getValueAt(i, 3)); // cột 3 là Trạng thái
            if ("Đã thu hồi".equals(status)) continue; // bỏ qua đã thu hồi
            try {
                client.recall(id);
                count++;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Thu hồi lỗi: " + ex.getMessage(), "Recall", JOptionPane.ERROR_MESSAGE);
            }
        }
        if (count > 0) {
            JOptionPane.showMessageDialog(this, "Đã gửi yêu cầu thu hồi cho " + count + " tin nhắn.");
            loadData();
        }
    }
}

