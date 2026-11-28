package beambox.model;

/** Another computer found on the network by the "Find devices" button. */
public class Device {

    private final String name;
    private final String ip;
    private final int port;

    public Device(String name, String ip, int port) {
        this.name = name;
        this.ip = ip;
        this.port = port;
    }

    public String getName() { return name; }
    public String getIp() { return ip; }
    public int getPort() { return port; }

    // JOptionPane shows this text in its list
    public String toString() {
        return name + "  (" + ip + ", port " + port + ")";
    }
}
