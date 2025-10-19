/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package chat_qth;

import javax.swing.*;
import java.awt.*;

import java.io.IOException;
import java.util.List;

/**
 * Simple chat UI that joins the multicast group and sends/receives messages.
 */
public class chat_online extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(chat_online.class.getName());

    private final String ip;
    private final int port;
    private final boolean leader;

    private MulticastChatClient client;
    private String groupId;
    private chat_qth.persist.ChatPersistence persist;
    private final chat_qth.dao.ParticipantsDAO participantsDAO = new chat_qth.dao.ParticipantsDAO();
    private final java.util.Map<String, Boolean> onlineMap = new java.util.concurrent.ConcurrentHashMap<>();
    // Known members to suppress join spam for existing members
    private final java.util.Set<String> knownMembers = java.util.concurrent.ConcurrentHashMap.newKeySet();
    // Track recalls that may arrive before the message is rendered
    private final java.util.Set<String> recalledPending = java.util.concurrent.ConcurrentHashMap.newKeySet();
    // Heartbeat timer to refresh own last_seen
    private javax.swing.Timer presenceTimer;
    // map msgId -> render positions using Swing Position to stay valid after edits
    private static class RenderEntry { javax.swing.text.Position startPos; int length; String sender; String ts; RenderEntry(javax.swing.text.Position p,int len,String snd,String ts){this.startPos=p;this.length=len;this.sender=snd;this.ts=ts;} }
    private final java.util.Map<String, RenderEntry> msgPos = new java.util.concurrent.ConcurrentHashMap<>();

    // UI
    private JTextArea chatArea;
    private JTextField input;
    private JButton sendBtn;
    private JButton leaveBtn;
    private JButton kickBtn;
    private JButton sendFileBtn;
    private JButton unsendBtn;
    private JList<String> participantsList;
    private JLabel infoLabel;
    private JLabel countLabel;
    private JButton adminPanelBtn;
    // Group info panel
    private JLabel groupNameValue;
    private JLabel ipValue;
    private JLabel portValue;

    /**
     * Creates new form chat_online
     */
    public chat_online() {
        this("239.0.0.1", 50000, false);
    }

    public chat_online(String ip, int port, boolean leader) {
        this.ip = ip;
        this.port = port;
        this.leader = leader;
        initComponents();
        setLocationRelativeTo(null);
        setTitle("Chat - " + ip + ":" + port + (leader ? " (Leader)" : ""));
        startClient();
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        // Đảm bảo đánh dấu offline khi đóng cửa sổ hoặc tắt app
        this.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) {
                markOfflineAndStop();
            }
            @Override public void windowClosed(java.awt.event.WindowEvent e) {
                markOfflineAndStop();
            }
        });
        // Shutdown hook khi JVM thoát đột ngột
        try {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try { markOffline(); } catch (Exception ignored) {}
            }, "chat-offline-hook"));
        } catch (Exception ignored) {}


        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        chatArea = new JTextArea(15, 40);
        chatArea.setEditable(false);
        chatArea.setLineWrap(false);
        chatArea.setWrapStyleWord(false);
        JScrollPane chatScroll = new JScrollPane(chatArea);

        input = new JTextField();
        sendBtn = new JButton("Send");
        leaveBtn = new JButton("Leave");
        kickBtn = new JButton("Kick");
        kickBtn.setEnabled(leader);
        sendFileBtn = new JButton("Send File");
        unsendBtn = new JButton("Unsend (My messages)");
        adminPanelBtn = new JButton("Admin Panel");
        participantsList = new JList<>(new DefaultListModel<>());
        JScrollPane partScroll = new JScrollPane(participantsList);
        String roleStr = String.valueOf(Session.getCurrentRole());
        infoLabel = new JLabel("User: " + Session.getCurrentUser() + " (Role: " + roleStr + ") | Group " + ip + ":" + port);
        countLabel = new JLabel("Participants: 0");

        JPanel bottom = new JPanel(new BorderLayout(6, 6));
        JPanel centerBox = new JPanel(new BorderLayout(4,4));
        // show admin panel button only for ADMIN
        adminPanelBtn.setVisible(Session.getCurrentRole() == AuthService.Role.ADMIN);
        // participants renderer: dot màu theo trạng thái online (xanh) / offline (đen)
        participantsList.setCellRenderer(new DefaultListCellRenderer() {
            private Icon statusIcon(boolean online) {
                Color c = online ? new Color(0,160,0) : Color.BLACK;
                int sz = 10;
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(sz, sz, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = img.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(c);
                g.fillOval(0, 0, sz - 1, sz - 1);
                g.dispose();
                return new ImageIcon(img);
            }
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                String name = String.valueOf(value);
                boolean online = Boolean.TRUE.equals(onlineMap.get(name));
                String role = (client == null) ? null : client.getRoleOf(name);
                String badge = role != null ? (" (" + role + ")") : "";
                lbl.setText(name + badge);
                lbl.setIcon(statusIcon(online));
                lbl.setIconTextGap(8);
                // tooltip with join time
                Long jt = (client == null) ? null : client.getJoinTimeMillis(name);
                if (jt != null) {
                    String ts = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date(jt));
                    lbl.setToolTipText((online?"Online":"Offline") + " | Role: " + role + " | Joined: " + ts);
                } else {
                    lbl.setToolTipText((online?"Online":"Offline") + (role!=null?" | Role: "+role: ""));
                }
                return lbl;
            }
        });
        centerBox.add(input, BorderLayout.CENTER);
        bottom.add(centerBox, BorderLayout.CENTER);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btns.add(countLabel);
        if (adminPanelBtn.isVisible()) btns.add(adminPanelBtn);
        btns.add(sendFileBtn);
        btns.add(unsendBtn);
        btns.add(sendBtn);
        btns.add(kickBtn);
        btns.add(leaveBtn);
        bottom.add(btns, BorderLayout.EAST);

        JPanel right = new JPanel(new BorderLayout(6,6));
        // Group info small panel
        JPanel groupInfo = new JPanel(new GridLayout(3, 2, 6, 2));
        groupInfo.setBorder(javax.swing.BorderFactory.createTitledBorder("Group Info"));
        groupInfo.add(new JLabel("Name:"));
        groupNameValue = new JLabel("");
        groupInfo.add(groupNameValue);
        groupInfo.add(new JLabel("IP:"));
        ipValue = new JLabel(ip);
        groupInfo.add(ipValue);
        groupInfo.add(new JLabel("Port:"));
        portValue = new JLabel(String.valueOf(port));
        groupInfo.add(portValue);
        // fill name from DB if available
        try {
            String gname = new chat_qth.dao.GroupsDAO().getNameByIpPort(ip, port);
            groupNameValue.setText(gname != null ? gname : "(Chưa lưu)");
        } catch (Exception e) {
            groupNameValue.setText("(Chưa lưu)");
        }
        JPanel rightTop = new JPanel(new BorderLayout());
        rightTop.add(groupInfo, BorderLayout.NORTH);
        rightTop.add(new JLabel("Participants"), BorderLayout.SOUTH);
        right.add(rightTop, BorderLayout.NORTH);
        right.add(partScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, chatScroll, right);
        split.setResizeWeight(0.8);

        getContentPane().setLayout(new BorderLayout(6, 6));
        getContentPane().add(infoLabel, BorderLayout.NORTH);
        getContentPane().add(split, BorderLayout.CENTER);
        getContentPane().add(bottom, BorderLayout.SOUTH);

        // actions
        sendBtn.addActionListener(_ -> doSend());
        input.addActionListener(_ -> doSend());
        leaveBtn.addActionListener(_ -> doLeave());
        kickBtn.addActionListener(_ -> doKick());
        sendFileBtn.addActionListener(_ -> doSendFile());
        unsendBtn.addActionListener(_ -> openMyMessages());
        adminPanelBtn.addActionListener(_ -> openAdminPanel());
        participantsList.addListSelectionListener(_ -> updateKickEnabled());

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void startClient() {
        try {
            String roleStr = String.valueOf(Session.getCurrentRole());
            client = new MulticastChatClient(Session.getCurrentUser(), roleStr, ip, port, leader);
            groupId = ip + "_" + port;
            // DB persistence helper
            persist = new chat_qth.persist.ChatPersistence(ip, port, Session.getCurrentUser());
            // Ensure participants/messages schema
            try { participantsDAO.ensureSchema(); } catch (Exception ignored) {}
            try { new chat_qth.dao.MessagesDAO().ensureSchema(); } catch (Exception ignored) {}
            // Mark self online in DB
            try { participantsDAO.join(ip, port, Session.getCurrentUser()); } catch (Exception ignored) {}

            // Load and display history from DB for this group with timestamp
            for (var e : persist.loadHistory()) {
                if (e.recalled || e.text == null) {
                    String ts = e.createdAt != null ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(e.createdAt) : "";
                    chatArea.append("[" + ts + "] [" + e.sender + "] (Tin nhắn đã được thu hồi)\n");
                } else {
                    appendMsgWithId(e.id, e.sender, e.text, e.createdAt);
                }
            }

            // Preload known members from DB to suppress join spam
            try {
                java.util.List<chat_qth.dao.ParticipantsDAO.Row> rows0 = participantsDAO.listAll(ip, port);
                for (var r : rows0) knownMembers.add(r.username);
            } catch (Exception ignored) {}

            // Wire callbacks and persist incoming lines
            client.setOnSystem(s -> {
                // Lọc bỏ các thông báo join/leave mặc định, chúng ta tự xử lý ở onUserJoin/onUserLeave
                String lower = s.toLowerCase();
                if (lower.contains("tham gia nhóm") || lower.contains("rời nhóm")) return;
                appendSystem(s); // không lưu SYSTEM vào DB
            });
            client.setOnMessageMeta((id, sender, text) -> {
                java.sql.Timestamp nowTs = new java.sql.Timestamp(System.currentTimeMillis());
                try {
                    persist.addMessage(id, sender, text);
                    // Nếu đã nhận RECALL trước đó, cập nhật DB ngay sau khi thêm tin
                    if (recalledPending.contains(id)) {
                        try { persist.recall(id); } catch (Exception ignored2) {}
                    }
                } catch (Exception ignored) {}
                appendMsgWithId(id, sender, text, nowTs);
            });
            client.setOnRecall(recallId -> {
                // Ghi nhận recall để xử lý cả trường hợp đến trước khi dòng được render
                recalledPending.add(recallId);
                try { persist.recall(recallId); } catch (Exception ignored) {}
                replaceWithRecalled(recallId);
            });

            client.setOnParticipants(list -> {
                // update online map: mark true for those in 'list'; others remain as-is until refresh from DB
                java.util.Set<String> onlineNow = new java.util.HashSet<>(list);
                for (String u : onlineNow) onlineMap.put(u, Boolean.TRUE);
                refreshParticipantsFromDb();
            });
            client.setOnUserJoin(u -> {
                onlineMap.put(u, Boolean.TRUE);
                try { participantsDAO.join(ip, port, u); } catch (Exception ignored) {}
                // Chỉ thông báo khi là thành viên hoàn toàn mới
                if (!knownMembers.contains(u)) {
                    knownMembers.add(u);
                    String ts = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
                    appendSystem(u + " đã tham gia nhóm. [" + ts + "]");
                }
                refreshParticipantsFromDb();
            });
            client.setOnUserLeave(u -> {
                onlineMap.put(u, Boolean.FALSE);
                try { participantsDAO.setOnline(ip, port, u, false); } catch (Exception ignored) {}
                // Luôn thông báo khi rời nhóm (Leave)
                String ts = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
                appendSystem(u + " đã rời nhóm. [" + ts + "]");
                refreshParticipantsFromDb();
            });

            new Thread(() -> {
                try {
                    client.start();
                } catch (IOException e) {
                    appendSystem("Không thể tham gia nhóm: " + e.getMessage());
                }
            }, "mc-start").start();

            // initial participants load from DB
            refreshParticipantsFromDb();
        } catch (Exception e) {
            appendSystem("Khởi tạo client lỗi: " + e.getMessage());
        }
    }

    private void doSend() {
        String text = input.getText().trim();
        if (text.isEmpty()) return;
        try {
            client.sendMessage(text);
            input.setText("");
        } catch (Exception e) {
            appendSystem("Gửi tin nhắn lỗi: " + e.getMessage());
        }
    }

    private void doKick() {
        String target = participantsList.getSelectedValue();
        if (target == null) return;
        if (target.equals(Session.getCurrentUser())) {
            appendSystem("Không thể tự kick chính mình.");
            return;
        }
        try {
            client.kick(target);
        } catch (Exception e) {
            appendSystem("Kick lỗi: " + e.getMessage());
        }
    }

    private void updateKickEnabled() {
        String sel = participantsList.getSelectedValue();
        AuthService.Role role = Session.getCurrentRole();
        boolean roleOk = role == AuthService.Role.ADMIN || role == AuthService.Role.TEACHER;
        boolean can = leader && roleOk && sel != null && !sel.equals(Session.getCurrentUser());
        kickBtn.setEnabled(can);
    }

    private void doSendFile() {
        JFileChooser fc = new JFileChooser();
        int res = fc.showOpenDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            java.io.File f = fc.getSelectedFile();
            if (f == null) return;
            if (f.length() > MulticastChatClient.MAX_FILE_SIZE) {
                appendSystem("Tập tin vượt quá 100MB.");
                return;
            }
            try {
                appendSystem("Đang gửi tệp: " + f.getName() + " (" + f.length() + " bytes)...");
                client.sendFile(f);
                appendSystem("Đã gửi tệp: " + f.getName());
            } catch (Exception e) {
                appendSystem("Gửi tệp lỗi: " + e.getMessage());
            }
        }
    }


    private void doLeave() {
        try {
            markOfflineAndStop();
        } finally {
            dispose();
            SwingUtilities.invokeLater(() -> new Group_chat().setVisible(true));
        }
    }

    private void appendSystem(String s) {
        SwingUtilities.invokeLater(() -> chatArea.append("[SYSTEM] " + s + "\n"));
    }

    private void appendMsg(String s) {
        SwingUtilities.invokeLater(() -> chatArea.append(s + "\n"));
    }

    private void markOffline() throws Exception {
        try { participantsDAO.setOnline(ip, port, Session.getCurrentUser(), false); } catch (Exception e) { throw e; }
    }

    private void markOfflineAndStop() {
        try { markOffline(); } catch (Exception ignored) {}
        try { if (client != null) client.stop(); } catch (Exception ignored) {}
        onlineMap.put(Session.getCurrentUser(), Boolean.FALSE);
        refreshParticipantsFromDb();
    }

    // Append a chat line and remember its position so we can replace on recall
    private void appendMsgWithId(String id, String sender, String text, java.sql.Timestamp createdAt) {
        SwingUtilities.invokeLater(() -> {
            String ts = createdAt != null ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(createdAt) : new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date());
            boolean isRecalled = recalledPending.contains(id);
            String content = isRecalled ? "(Tin nhắn đã được thu hồi)" : text;
            String line = "[" + ts + "] [" + sender + "] " + content + "\n";
            javax.swing.text.Document doc = chatArea.getDocument();
            int start = doc.getLength();
            try {
                // Append first, then create a Position anchored at the START of this line.
                chatArea.append(line);
                javax.swing.text.Position pos = doc.createPosition(start);
                msgPos.put(id, new RenderEntry(pos, line.length(), sender, ts));
            } catch (Exception ex) {
                chatArea.append(line);
            }
        });
    }

    // Replace previously rendered message line by a recalled placeholder
    public void replaceWithRecalled(String id) {
        SwingUtilities.invokeLater(() -> {
            RenderEntry re = msgPos.get(id);
            if (re == null) {
                // If message hasn't been rendered yet, remember to replace when it arrives
                recalledPending.add(id);
                return;
            }
            try {
                String repl = "[" + re.ts + "] [" + re.sender + "] (Tin nhắn đã được thu hồi)\n";
                javax.swing.text.Document doc = chatArea.getDocument();
                int start = re.startPos.getOffset();
                int len = re.length;

                // Ensure the removal does not go out of bounds
                if (start + len > doc.getLength()) {
                    len = doc.getLength() - start;
                }
                if (len < 0) len = 0;

                doc.remove(start, len);
                doc.insertString(start, repl, null);
                // Update the length for the new content
                re.length = repl.length();
            } catch (Exception ex) {
                // Fallback, though should be avoided.
                appendSystem("Lỗi khi cập nhật tin nhắn đã thu hồi.");
            }
        });
    }
    // Reload entire history from DB and rebuild UI positions
    private void reloadAllFromDb() {
        SwingUtilities.invokeLater(() -> {
            try {
                chatArea.setText("");
                msgPos.clear();
                for (var e : persist.loadHistory()) {
                    if (e.recalled || e.text == null) {
                        String ts = e.createdAt != null ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(e.createdAt) : "";
                        chatArea.append("[" + ts + "] [" + e.sender + "] (Tin nhắn đã được thu hồi)\n");
                    } else {
                        appendMsgWithId(e.id, e.sender, e.text, e.createdAt);
                    }
                }
            } catch (Exception ignored) {}
        });
    }

    private void openMyMessages() {
        MyMessagesDialog dlg = new MyMessagesDialog(this, groupId, Session.getCurrentUser(), client, persist);
        dlg.setVisible(true);
    }

    private void refreshParticipantsFromDb() {
        SwingUtilities.invokeLater(() -> {
            try {
                java.util.List<chat_qth.dao.ParticipantsDAO.Row> rows = participantsDAO.listAll(ip, port);
                DefaultListModel<String> model = new DefaultListModel<>();
                int online = 0;
                for (var r : rows) {
                    model.addElement(r.username);
                    onlineMap.put(r.username, r.online);
                    if (r.online) online++;
                }
                participantsList.setModel(model);
                countLabel.setText("Participants: " + online + " / " + rows.size());
            } catch (Exception e) {
                // ignore UI errors
            }
        });
    }

    private void updateParticipants(List<String> parts) {
        SwingUtilities.invokeLater(() -> {
            DefaultListModel<String> model = new DefaultListModel<>();
            for (String p : parts) model.addElement(p);
            participantsList.setModel(model);
            countLabel.setText("Participants: " + parts.size());
        });
    }

    private void openAdminPanel() {
        if (Session.getCurrentRole() != AuthService.Role.ADMIN) {
            JOptionPane.showMessageDialog(this, "Chỉ ADMIN được phép mở Admin Panel.", "Permission", JOptionPane.WARNING_MESSAGE);
            return;
        }
        AdminPanel dlg = new AdminPanel(this, new AuthServiceDb(), client);
        dlg.setVisible(true);
    }


    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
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
        java.awt.EventQueue.invokeLater(() -> new chat_online().setVisible(true));
    }
}
