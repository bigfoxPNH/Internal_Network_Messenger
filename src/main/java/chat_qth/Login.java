/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package chat_qth;

import javax.swing.*;
import java.awt.*;

/**
 * Login/Register UI integrating with AuthService. Navigates to Group_chat on success.
 */
public class Login extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(Login.class.getName());

    // Services
    private final AuthServiceDb auth = new AuthServiceDb();

    // UI components
    private JTabbedPane tabs;
    private JPanel loginPanel;
    private JPanel registerPanel;

    // Login tab components
    private JTextField loginUsername;
    private JPasswordField loginPassword;
    private JButton loginBtn;
    // Extra login elevation field
    private JPasswordField tempAdminCodeField;

    // Register tab components
    private JTextField regUsername;
    private JPasswordField regPassword;
    private JPasswordField regPasswordConfirm;
    private JComboBox<AuthService.Role> regRole;
    private JPasswordField adminCodeField;
    private JButton registerBtn;

    /**
     * Creates new form Login
     */
    public Login() {
        initComponents();
        setLocationRelativeTo(null);
    }


    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        setTitle("Chat QTH - Login");
        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        tabs = new JTabbedPane();
        loginPanel = new JPanel(new GridBagLayout());
        registerPanel = new JPanel(new GridBagLayout());

        // Build Login tab
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        loginUsername = new JTextField(20);
        loginPassword = new JPasswordField(20);
        tempAdminCodeField = new JPasswordField(20);
        loginBtn = new JButton("Login");

        int row = 0;
        gbc.gridx = 0; gbc.gridy = row; loginPanel.add(new JLabel("Username"), gbc);
        gbc.gridx = 1; loginPanel.add(loginUsername, gbc);
        row++;
        gbc.gridx = 0; gbc.gridy = row; loginPanel.add(new JLabel("Password"), gbc);
        gbc.gridx = 1; loginPanel.add(loginPassword, gbc);
        row++;
        gbc.gridx = 0; gbc.gridy = row; loginPanel.add(new JLabel("Admin Code (optional)"), gbc);
        gbc.gridx = 1; loginPanel.add(tempAdminCodeField, gbc);
        row++;
        gbc.gridx = 1; gbc.gridy = row; gbc.anchor = GridBagConstraints.EAST; loginPanel.add(loginBtn, gbc);

        // Build Register tab
        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.insets = new Insets(6, 8, 6, 8);
        gbc2.anchor = GridBagConstraints.WEST;
        gbc2.fill = GridBagConstraints.HORIZONTAL;
        regRole = new JComboBox<>(AuthService.Role.values());
        regRole.setSelectedItem(AuthService.Role.STUDENT);
        adminCodeField = new JPasswordField(20);

        regUsername = new JTextField(20);
        regPassword = new JPasswordField(20);
        regPasswordConfirm = new JPasswordField(20);
        registerBtn = new JButton("Register");

        int rrow = 0;
        gbc2.gridx = 0; gbc2.gridy = rrow; registerPanel.add(new JLabel("Username"), gbc2);
        gbc2.gridx = 1; registerPanel.add(regUsername, gbc2);
        rrow++;
        gbc2.gridx = 0; gbc2.gridy = rrow; registerPanel.add(new JLabel("Password"), gbc2);
        gbc2.gridx = 1; registerPanel.add(regPassword, gbc2);
        rrow++;
        gbc2.gridx = 0; gbc2.gridy = rrow; registerPanel.add(new JLabel("Confirm Password"), gbc2);
        gbc2.gridx = 1; registerPanel.add(regPasswordConfirm, gbc2);
        rrow++;
        gbc2.gridx = 0; gbc2.gridy = rrow; registerPanel.add(new JLabel("Role"), gbc2);
        gbc2.gridx = 1; registerPanel.add(regRole, gbc2);
        rrow++;
        gbc2.gridx = 0; gbc2.gridy = rrow; registerPanel.add(new JLabel("Admin Code (for Admin/Teacher)"), gbc2);
        gbc2.gridx = 1; registerPanel.add(adminCodeField, gbc2);
        rrow++;
        gbc2.gridx = 1; gbc2.gridy = rrow; gbc2.anchor = GridBagConstraints.EAST; registerPanel.add(registerBtn, gbc2);

        tabs.addTab("Login", loginPanel);
        tabs.addTab("Register", registerPanel);

        // Layout frame
        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(tabs, javax.swing.GroupLayout.DEFAULT_SIZE, 480, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(tabs, javax.swing.GroupLayout.DEFAULT_SIZE, 240, Short.MAX_VALUE)
        );

        // Wire actions
        loginBtn.addActionListener(_ -> doLogin());
        registerBtn.addActionListener(_ -> doRegister());
        loginPassword.addActionListener(_ -> doLogin());
        regPasswordConfirm.addActionListener(_ -> doRegister());

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void doLogin() {
        String user = loginUsername.getText().trim();
        char[] pw = loginPassword.getPassword();
        if (user.isEmpty() || pw.length == 0) {
            JOptionPane.showMessageDialog(this, "Enter username and password", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean ok = false;
        try {
            ok = auth.login(user, new String(pw));
        } catch (Exception ex) {
            logger.log(java.util.logging.Level.SEVERE, "Login error", ex);
        } finally {
            java.util.Arrays.fill(pw, '\0');
        }
        if (ok) {
            Session.setCurrentUser(user);
            try {
                Session.setCurrentRole(auth.getRole(user));
                String tcode = new String(tempAdminCodeField.getPassword());
                if (!tcode.isBlank() && AuthService.isValidAdminCode(tcode)) {
                    Session.setCurrentRole(AuthService.Role.ADMIN); // temporary elevation for this session
                }
                java.util.Arrays.fill(tcode.toCharArray(), '\0');
            } catch (Exception ignored) {}
            SwingUtilities.invokeLater(() -> {
                new Group_chat().setVisible(true);
                dispose();
            });
        } else {
            JOptionPane.showMessageDialog(this, "Invalid credentials", "Login Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doRegister() {
        String user = regUsername.getText().trim();
        String p1 = new String(regPassword.getPassword());
        String p2 = new String(regPasswordConfirm.getPassword());
        if (user.isEmpty() || p1.isEmpty() || p2.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fill all fields", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!p1.equals(p2)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        // Lấy role đã chọn và kiểm tra Admin code nếu cần
        AuthService.Role chosenRole = (AuthService.Role) regRole.getSelectedItem();
        if (chosenRole == null) chosenRole = AuthService.Role.STUDENT;
        if ((chosenRole == AuthService.Role.ADMIN || chosenRole == AuthService.Role.TEACHER)) {
            String adminCode = new String(adminCodeField.getPassword());
            if (!AuthService.isValidAdminCode(adminCode)) {
                JOptionPane.showMessageDialog(this, "Sai Admin Code để đăng ký vai trò " + chosenRole,
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        boolean ok = false;
        try {
            ok = auth.register(user, p1, chosenRole);
        } catch (Exception ex) {
            logger.log(java.util.logging.Level.SEVERE, "Register error", ex);
        } finally {
            // clear sensitive
            java.util.Arrays.fill(p1.toCharArray(), '\0');
            java.util.Arrays.fill(p2.toCharArray(), '\0');
        }
        if (ok) {
            JOptionPane.showMessageDialog(this, "Registration successful. You can now login.");
            tabs.setSelectedIndex(0);
            loginUsername.setText(user);
            loginPassword.requestFocusInWindow();
        } else {
            JOptionPane.showMessageDialog(this, "Username exists or invalid password (min 4 chars)", "Registration Failed", JOptionPane.ERROR_MESSAGE);
        }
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
        java.awt.EventQueue.invokeLater(() -> new Login().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}
