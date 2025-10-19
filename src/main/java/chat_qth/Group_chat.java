/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package chat_qth;

import javax.swing.*;
import java.awt.*;

/**
 * Group selection UI with multicast IP/port validation and Create/Join.
 */
public class Group_chat extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(Group_chat.class.getName());

    private JTextField ipField;
    private JSpinner portSpinner;
    private JTextField nameField;
    private JButton createBtn;
    private JButton joinBtn;
    private JButton logoutBtn;
    private JLabel userLabel;

    private final GroupsRegistryDb groups = new GroupsRegistryDb();

    /**
     * Creates new form Group_chat
     */
    public Group_chat() {
        initComponents();
        setLocationRelativeTo(null);
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        setTitle("Chat QTH - Group");
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        String roleStr = String.valueOf(Session.getCurrentRole());
        userLabel = new JLabel("User: " + (Session.getCurrentUser() == null ? "(not logged)" : Session.getCurrentUser()) + " (Role: " + roleStr + ")");
        ipField = new JTextField("239.0.0.1", 16);
        // Yêu cầu: port phải có ít nhất 4 chữ số (>=1000)
        portSpinner = new JSpinner(new SpinnerNumberModel(50000, 1000, 65535, 1));
        // Tắt phân cách hàng nghìn, commit khi edit hợp lệ
        try {
            JSpinner.NumberEditor ed = new JSpinner.NumberEditor(portSpinner, "#");
            portSpinner.setEditor(ed);
            javax.swing.JFormattedTextField tf = ed.getTextField();
            javax.swing.text.DefaultFormatter fmt = (javax.swing.text.DefaultFormatter) tf.getFormatter();
            fmt.setCommitsOnValidEdit(true);
        } catch (Exception ignored) {}
        createBtn = new JButton("Create Group");
        joinBtn = new JButton("Join Group");

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2; panel.add(userLabel, gbc);
        row++;
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; panel.add(new JLabel("Multicast IP (239.x.x.x)"), gbc);
        gbc.gridx = 1; panel.add(ipField, gbc);
        row++;
        gbc.gridx = 0; gbc.gridy = row; panel.add(new JLabel("Port (>=1000)"), gbc);
        gbc.gridx = 1; panel.add(portSpinner, gbc);
        row++;
        gbc.gridx = 0; gbc.gridy = row; panel.add(new JLabel("Group Name (for Create)"), gbc);
        nameField = new JTextField(16);
        gbc.gridx = 1; panel.add(nameField, gbc);
        row++;
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        logoutBtn = new JButton("Logout");
        btns.add(logoutBtn);
        btns.add(createBtn);
        btns.add(joinBtn);
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2; panel.add(btns, gbc);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(panel, javax.swing.GroupLayout.DEFAULT_SIZE, 460, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(panel, javax.swing.GroupLayout.DEFAULT_SIZE, 200, Short.MAX_VALUE)
        );

        // restrict create to ADMIN/TEACHER
        AuthService.Role role = Session.getCurrentRole();
        boolean canCreate = role == AuthService.Role.ADMIN || role == AuthService.Role.TEACHER;
        createBtn.setEnabled(canCreate);
        if (!canCreate) createBtn.setToolTipText("Only ADMIN/TEACHER can create groups");

        createBtn.addActionListener(_ -> onCreate());
        joinBtn.addActionListener(_ -> onJoin());
        logoutBtn.addActionListener(_ -> onLogout());

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void onCreate() {
        AuthService.Role role = Session.getCurrentRole();
        boolean canCreate = role == AuthService.Role.ADMIN || role == AuthService.Role.TEACHER;
        if (!canCreate) {
            JOptionPane.showMessageDialog(this, "Chỉ ADMIN/TEACHER được phép tạo nhóm.", "Permission", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String ip = ipField.getText().trim();
        int port = (Integer) portSpinner.getValue();
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        if (!NetUtil.isValidPrivateMulticast(ip)) {
            JOptionPane.showMessageDialog(this, "IP phải thuộc dải multicast 239.0.0.0/8", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!NetUtil.isValidPort(port)) {
            JOptionPane.showMessageDialog(this, "Port phải có ít nhất 4 chữ số (>=1000)", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (name.isBlank()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập tên nhóm", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (groups.nameExists(name)) {
            JOptionPane.showMessageDialog(this, "Tên nhóm đã được sử dụng, vui lòng nhập tên khác", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (groups.ipPortExists(ip, port)) {
            JOptionPane.showMessageDialog(this, "Địa chỉ IP hoặc Port đã được sử dụng, vui lòng nhập lại", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!groups.add(name, ip, port)) {
            JOptionPane.showMessageDialog(this, "Không thể tạo nhóm. Vui lòng kiểm tra lại thông tin.", "Create Group", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            new chat_online(ip, port, true).setVisible(true);
            dispose();
        });
    }

    private void onJoin() {
        String ip = ipField.getText().trim();
        int port = (Integer) portSpinner.getValue();
        if (!NetUtil.isValidPrivateMulticast(ip)) {
            JOptionPane.showMessageDialog(this, "IP phải thuộc dải multicast 239.0.0.0/8", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!NetUtil.isValidPort(port)) {
            JOptionPane.showMessageDialog(this, "Port phải có ít nhất 4 chữ số (>=1000)", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        GroupsRegistryDb.GroupRec gr = groups.findByIpPort(ip, port);
        if (gr == null) {
            JOptionPane.showMessageDialog(this, "Nhóm không tồn tại hoặc chưa được tạo. Vui lòng kiểm tra IP/Port hoặc tạo nhóm trước.", "Join Group", JOptionPane.WARNING_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> {
            new chat_online(ip, port, false).setVisible(true);
            dispose();
        });
    }

    private void onLogout() {
        Session.setCurrentUser(null);
        Session.setCurrentRole(null);
        SwingUtilities.invokeLater(() -> {
            new Login().setVisible(true);
            dispose();
        });
    }

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new Group_chat().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}
