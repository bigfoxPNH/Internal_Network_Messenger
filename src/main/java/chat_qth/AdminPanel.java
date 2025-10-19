package chat_qth;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.util.List;

/**
 * Simple Admin Panel dialog to view and change user roles (local demo).
 * Only intended for ADMIN sessions. Persists changes to the local CSV via AuthService.
 */
public class AdminPanel extends JDialog {
    private final AuthServiceDb auth;
    private final MulticastChatClient client; // optional, can be null
    private JTable table;
    private DefaultTableModel model;
    private JButton applyBtn;
    private JButton closeBtn;

    public AdminPanel(Frame owner, AuthServiceDb auth, MulticastChatClient client) {
        super(owner, "Admin Panel - Manage Roles", true);
        this.auth = auth;
        this.client = client;
        initUI();
        setSize(520, 380);
        setLocationRelativeTo(owner);
    }

    private void initUI() {
        model = new DefaultTableModel(new Object[] {"Username", "Role"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return col == 1; }
        };
        table = new JTable(model);
        table.setFillsViewportHeight(true);

        // Role column editor as combobox
        TableColumn roleCol = table.getColumnModel().getColumn(1);
        JComboBox<AuthService.Role> combo = new JComboBox<>(AuthService.Role.values());
        roleCol.setCellEditor(new DefaultCellEditor(combo));

        loadUsers();

        applyBtn = new JButton("Apply Changes");
        closeBtn = new JButton("Close");

        applyBtn.addActionListener(_ -> applyChanges());
        closeBtn.addActionListener(_ -> dispose());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(applyBtn);
        btns.add(closeBtn);

        getContentPane().setLayout(new BorderLayout(8,8));
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        getContentPane().add(btns, BorderLayout.SOUTH);
    }

    private void loadUsers() {
        model.setRowCount(0);
        try {
            List<AuthService.UserRecord> list = auth.getAllUsers();
            for (AuthService.UserRecord ur : list) {
                model.addRow(new Object[] { ur.username, ur.role });
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Không tải được danh sách người dùng: " + e.getMessage(),
                    "Admin Panel", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void applyChanges() {
        // Commit any ongoing edit
        if (table.isEditing()) {
            TableCellEditor ed = table.getCellEditor();
            if (ed != null) ed.stopCellEditing();
        }
        int rows = model.getRowCount();
        int changed = 0;
        for (int i = 0; i < rows; i++) {
            String user = String.valueOf(model.getValueAt(i, 0));
            Object r = model.getValueAt(i, 1);
            if (!(r instanceof AuthService.Role)) continue;
            AuthService.Role role = (AuthService.Role) r;
            try {
                if (auth.setRole(user, role)) {
                    changed++;
                    if (client != null) {
                        try { client.broadcastRole(user, role.name()); } catch (Exception ignored) {}
                    }
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Không thể cập nhật vai trò cho " + user + ": " + e.getMessage(),
                        "Admin Panel", JOptionPane.ERROR_MESSAGE);
            }
        }
        JOptionPane.showMessageDialog(this, "Applied " + changed + " change(s).", "Admin Panel", JOptionPane.INFORMATION_MESSAGE);
        loadUsers();
    }
}

