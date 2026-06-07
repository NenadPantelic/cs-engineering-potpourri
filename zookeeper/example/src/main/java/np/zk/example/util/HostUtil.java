package np.zk.example.util;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class HostUtil {

    private HostUtil() {
    }

    private static String ipPort = null;

    public static String getHostPortOfServer() {
        if (ipPort != null) {
            return ipPort;
        }

        String ip;
        try {
            ip = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            throw new RuntimeException("Failed to fetch IP", e);
        }

        int port = Integer.parseInt(System.getProperty("server.port"));
        ipPort = String.format("%s:%d", ip, port);
        return ipPort;
    }
}
