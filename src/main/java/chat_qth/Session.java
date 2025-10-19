package chat_qth;

public class Session {
    private static String currentUser;
    private static AuthService.Role currentRole;

    public static String getCurrentUser() { return currentUser; }
    public static void setCurrentUser(String user) { currentUser = user; }

    public static AuthService.Role getCurrentRole() { return currentRole; }
    public static void setCurrentRole(AuthService.Role role) { currentRole = role; }
}

