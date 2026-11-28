package beambox.util;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

/** Small helper methods used in many places. */
public class Utils {

    /** 1536 becomes "1.5 KB", and so on. */
    public static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format("%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024) {
            return String.format("%.1f MB", mb);
        }
        return String.format("%.2f GB", mb / 1024.0);
    }

    public static String formatSpeed(double bytesPerSecond) {
        return formatSize((long) bytesPerSecond) + "/s";
    }

    /**
     * If "photo.jpg" already exists in the folder, return "photo (1).jpg",
     * then "photo (2).jpg" and so on, so a received file never overwrites another.
     */
    public static File uniqueFile(File folder, String name) {
        File file = new File(folder, name);
        if (!file.exists()) {
            return file;
        }

        String base = name;
        String extension = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            extension = name.substring(dot);
        }

        int count = 1;
        while (file.exists()) {
            file = new File(folder, base + " (" + count + ")" + extension);
            count++;
        }
        return file;
    }

    /** IP address(es) of this computer on the local network, e.g. "192.168.1.5". */
    public static String getLocalIp() {
        String result = "";
        try {
            Enumeration<NetworkInterface> cards = NetworkInterface.getNetworkInterfaces();
            while (cards.hasMoreElements()) {
                NetworkInterface card = cards.nextElement();
                if (!card.isUp() || card.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = card.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    // only normal IPv4 addresses of a private network
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        if (result.length() > 0) {
                            result = result + " / ";
                        }
                        result = result + address.getHostAddress();
                    }
                }
            }
        } catch (SocketException e) {
            // ignore, we return the fallback below
        }
        if (result.length() == 0) {
            result = "127.0.0.1";
        }
        return result;
    }

    /** Name of this computer, shown to others in "Find devices". */
    public static String getDeviceName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "BeamBox PC";
        }
    }

    /** Closes a stream or socket and ignores the error if closing fails. */
    public static void closeQuietly(Closeable thing) {
        if (thing != null) {
            try {
                thing.close();
            } catch (IOException e) {
                // nothing useful we can do here
            }
        }
    }
}
