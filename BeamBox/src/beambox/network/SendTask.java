package beambox.network;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import beambox.model.TransferListener;
import beambox.model.TransferStatus;
import beambox.model.TransferTask;
import beambox.util.Utils;

/**
 * Sends ONE file to another computer. Each SendTask runs in its own thread,
 * which is how several files can be sent at the same time.
 *
 * Conversation with the receiver (the "protocol"):
 *   sender   -> "BEAMBOX1", file name, file size
 *   receiver -> "OK"  (or "NO|reason")
 *   sender   -> the bytes of the file
 *   receiver -> "DONE"
 */
public class SendTask extends TransferTask {

    private final File file;
    private final String host;
    private final int port;
    private volatile Socket socket;

    public SendTask(File file, String host, int port, TransferListener listener) {
        super(file.getName(), file.length(), host + ":" + port, listener);
        this.file = file;
        this.host = host;
        this.port = port;
    }

    public String getType() {
        return "Send";
    }

    protected void closeConnection() {
        Utils.closeQuietly(socket);
    }

    public void run() {
        DataOutputStream out = null;
        DataInputStream in = null;
        FileInputStream fileIn = null;

        try {
            if (cancelled) {
                changeStatus(TransferStatus.CANCELLED, "Cancelled by you");
                return;
            }

            // 1. connect (give up after 5 seconds)
            changeStatus(TransferStatus.CONNECTING, "to " + host);
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 5000);
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));

            // 2. introduce the file
            out.writeUTF(PROTOCOL);
            out.writeUTF(fileName);
            out.writeLong(fileSize);
            out.flush();

            // 3. wait until the receiver says yes (the user may be deciding)
            changeStatus(TransferStatus.WAITING, "Waiting for the receiver to accept");
            String reply = in.readUTF();
            if (!reply.equals("OK")) {
                String reason = "The receiver declined the file";
                if (reply.startsWith("NO|")) {
                    reason = reply.substring(3);
                }
                throw new TransferException(reason);
            }

            // 4. send the file piece by piece
            fileIn = new FileInputStream(file);
            byte[] buffer = new byte[BUFFER_SIZE];
            long sent = 0;
            int count;

            markStarted();
            changeStatus(TransferStatus.TRANSFERRING, "");

            while (!cancelled && (count = fileIn.read(buffer)) != -1) {
                out.write(buffer, 0, count);
                sent = sent + count;
                updateProgress(sent);
            }

            if (cancelled) {
                changeStatus(TransferStatus.CANCELLED, "Cancelled by you");
                return;
            }
            if (sent != fileSize) {
                throw new TransferException("The file changed while it was being sent");
            }
            out.flush();
            updateProgress(sent);

            // 5. wait for the receiver to confirm it got everything
            String done = in.readUTF();
            if (!done.equals("DONE")) {
                throw new TransferException("The receiver did not confirm the file");
            }

            markFinished();
            changeStatus(TransferStatus.COMPLETED, "Sent successfully");

        } catch (TransferException e) {
            fail(e.getMessage());
        } catch (UnknownHostException e) {
            fail("Unknown host: " + host);
        } catch (ConnectException e) {
            fail("Connection refused. Is the receiver running on this port?");
        } catch (SocketTimeoutException e) {
            fail("Connection timed out. Check the IP address.");
        } catch (FileNotFoundException e) {
            fail("File not found or is being used: " + file.getName());
        } catch (IOException e) {
            fail("Connection lost (" + describe(e) + ")");
        } finally {
            // always close everything, whether it worked or not
            Utils.closeQuietly(fileIn);
            Utils.closeQuietly(out);
            Utils.closeQuietly(in);
            closeConnection();
        }
    }
}
