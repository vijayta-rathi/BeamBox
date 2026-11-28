package beambox.network;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

import beambox.model.TransferListener;
import beambox.util.Utils;

/**
 * Waits for other computers to connect (the "server" side).
 * It runs in its own thread, and for every connection that arrives it
 * starts a new ReceiveTask thread, so many files can arrive at once.
 */
public class ReceiverServer implements Runnable {

    private final int port;
    private final TransferListener listener;
    private volatile File folder;
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    public ReceiverServer(int port, File folder, TransferListener listener) {
        this.port = port;
        this.folder = folder;
        this.listener = listener;
    }

    /** Opens the port. Throws BindException if another program already uses it. */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        Thread thread = new Thread(this, "BeamBox-Listener");
        thread.setDaemon(true);
        thread.start();
    }

    public void run() {
        while (running) {
            try {
                Socket client = serverSocket.accept();      // blocks until someone connects
                ReceiveTask task = new ReceiveTask(client, folder, listener);
                Thread thread = new Thread(task, "receive-" + task.getId());
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (running) {
                    System.err.println("Listener problem: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        running = false;
        Utils.closeQuietly(serverSocket);   // this also wakes up accept()
    }

    public void setFolder(File folder) {
        this.folder = folder;
    }
}
