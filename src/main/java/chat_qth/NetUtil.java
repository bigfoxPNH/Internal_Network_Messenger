package chat_qth;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class NetUtil {
    public static boolean isValidPrivateMulticast(String ip) {
        try {
            InetAddress addr = InetAddress.getByName(ip);
            byte[] b = addr.getAddress();
            int first = b[0] & 0xFF;
            // 239.0.0.0/8
            return addr.isMulticastAddress() && first == 239;
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public static boolean isValidPort(int port) {
        // Yêu cầu: chỉ cần >= 1000 (4 chữ số). Ta vẫn chặn trên 65535 theo chuẩn UDP.
        return port >= 1000 && port <= 65535;
    }
}

