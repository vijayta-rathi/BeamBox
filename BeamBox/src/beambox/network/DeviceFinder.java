package beambox.network;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;

import beambox.model.Device;

/**
 * Finds other BeamBox computers using UDP (datagram) messages.
 *
 * Receiving side: start() listens on UDP port 5051 and answers questions.
 * Sending side:   scan() shouts "who is there?" to the whole network and
 *                 collects the answers for two seconds.
 */
public class DeviceFinder implements Runnable {

    public static final int DISCOVERY_PORT = 5051;
    private static final String QUESTION = "BEAMBOX_WHO_IS_THERE";
    private static final String ANSWER = "BEAMBOX_HERE";

    private final String deviceName;
    private final int tcpPort;
    private DatagramSocket socket;
    private volatile boolean running = false;

    public DeviceFinder(String deviceName, int tcpPort) {
        this.deviceName = deviceName;
        this.tcpPort = tcpPort;
    }

    public void start() throws SocketException {
        socket = new DatagramSocket(null);
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(DISCOVERY_PORT));
        running = true;
        Thread thread = new Thread(this, "BeamBox-Discovery");
        thread.setDaemon(true);
        thread.start();
    }

    // answers every question with "I am <name>, send me files on <port>"
    public void run() {
        byte[] buffer = new byte[512];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String text = new String(packet.getData(), 0, packet.getLength(), "UTF-8");
                if (QUESTION.equals(text)) {
                    byte[] data = (ANSWER + "|" + deviceName + "|" + tcpPort).getBytes("UTF-8");
                    socket.send(new DatagramPacket(data, data.length, packet.getAddress(), packet.getPort()));
                }
            } catch (IOException e) {
                if (running) {
                    System.err.println("Discovery problem: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        if (socket != null) {
            socket.close();
        }
    }

    /** Looks for devices for about 2 seconds. Call it from a background thread. */
    public static ArrayList<Device> scan() {
        ArrayList<Device> found = new ArrayList<Device>();
        DatagramSocket scanSocket = null;

        try {
            scanSocket = new DatagramSocket();
            scanSocket.setBroadcast(true);
            scanSocket.setSoTimeout(500);

            byte[] question = QUESTION.getBytes("UTF-8");
            scanSocket.send(new DatagramPacket(question, question.length,
                    InetAddress.getByName("255.255.255.255"), DISCOVERY_PORT));

            long endTime = System.currentTimeMillis() + 2000;
            byte[] buffer = new byte[512];

            while (System.currentTimeMillis() < endTime) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    scanSocket.receive(packet);
                    String text = new String(packet.getData(), 0, packet.getLength(), "UTF-8");
                    String[] parts = text.split("\\|");

                    if (parts.length == 3 && parts[0].equals(ANSWER)) {
                        String ip = packet.getAddress().getHostAddress();
                        int port = Integer.parseInt(parts[2]);
                        if (!alreadyFound(found, ip, port)) {
                            found.add(new Device(parts[1], ip, port));
                        }
                    }
                } catch (SocketTimeoutException e) {
                    // nobody answered in the last half second, keep waiting until time is up
                } catch (NumberFormatException e) {
                    // a strange message, ignore it
                }
            }
        } catch (IOException e) {
            System.err.println("Scan problem: " + e.getMessage());
        } finally {
            if (scanSocket != null) {
                scanSocket.close();
            }
        }
        return found;
    }

    private static boolean alreadyFound(ArrayList<Device> list, String ip, int port) {
        for (int i = 0; i < list.size(); i++) {
            Device d = list.get(i);
            if (d.getIp().equals(ip) && d.getPort() == port) {
                return true;
            }
        }
        return false;
    }
}
