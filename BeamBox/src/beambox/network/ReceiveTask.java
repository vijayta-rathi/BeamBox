package beambox.network;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;

import beambox.model.TransferListener;
import beambox.model.TransferStatus;
import beambox.model.TransferTask;
import beambox.util.Utils;

/**
 * Receives ONE file from a connected sender. The ReceiverServer creates one
 * of these (running in its own thread) for every incoming connection.
 */
public class ReceiveTask extends TransferTask {

    private final Socket socket;
    private final File folder;

    public ReceiveTask(Socket socket, File folder, TransferListener listener) {
        super("(incoming file)", 0, socket.getInetAddress().getHostAddress(), listener);
        this.socket = socket;
        this.folder = folder;
    }

    public String getType() {
        return "Receive";
    }

    protected void closeConnection() {
        Utils.closeQuietly(socket);
    }

    public void run() {
        DataInputStream in = null;
        DataOutputStream out = null;
        FileOutputStream fileOut = null;
        File target = null;
        boolean headerRead = false;
        boolean completed = false;

        try {
            // if the sender goes silent for 30 seconds we stop waiting
            socket.setSoTimeout(30000);
            in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));

            // 1. read who is talking and which file is coming
            String hello = in.readUTF();
            if (!PROTOCOL.equals(hello)) {
                throw new TransferException("Connection was not from BeamBox");
            }
            String name = in.readUTF();
            long size = in.readLong();
            if (size < 0) {
                throw new TransferException("Invalid file size");
            }

            // never trust the file name: keep only the last part so
            // a name like "..\..\windows\x" cannot escape our folder
            name = new File(name.replace('\\', '/')).getName();
            if (name.length() == 0) {
                name = "received-file";
            }
            fileName = name;
            fileSize = size;
            headerRead = true;
            listener.onTaskAdded(this);

            // 2. decide: ask the user, check the folder and the disk space
            changeStatus(TransferStatus.WAITING, "Waiting for your answer");
            if (!listener.onIncomingRequest(fileName, fileSize, peer)) {
                out.writeUTF("NO|The receiver declined the file");
                out.flush();
                changeStatus(TransferStatus.CANCELLED, "You declined this file");
                return;
            }
            if (!folder.isDirectory()) {
                out.writeUTF("NO|The receiver's save folder is missing");
                out.flush();
                throw new TransferException("Save folder does not exist");
            }
            if (folder.getUsableSpace() < fileSize) {
                out.writeUTF("NO|Not enough free disk space on the receiver");
                out.flush();
                throw new TransferException("Not enough free disk space");
            }
            out.writeUTF("OK");
            out.flush();

            // 3. receive the bytes and write them to disk
            target = Utils.uniqueFile(folder, fileName);
            fileOut = new FileOutputStream(target);
            byte[] buffer = new byte[BUFFER_SIZE];
            long received = 0;

            markStarted();
            changeStatus(TransferStatus.TRANSFERRING, "");

            while (!cancelled && received < fileSize) {
                // never read more than what is still missing
                int wanted = (int) Math.min(buffer.length, fileSize - received);
                int count = in.read(buffer, 0, wanted);
                if (count == -1) {
                    throw new TransferException("The sender disconnected before the file was complete");
                }
                fileOut.write(buffer, 0, count);
                received = received + count;
                updateProgress(received);
            }

            if (cancelled) {
                changeStatus(TransferStatus.CANCELLED, "Cancelled by you");
                return;
            }
            updateProgress(received);

            // 4. close the file, then tell the sender we are happy
            fileOut.close();
            fileOut = null;
            out.writeUTF("DONE");
            out.flush();

            completed = true;
            markFinished();
            changeStatus(TransferStatus.COMPLETED, "Saved as " + target.getName());

        } catch (TransferException e) {
            if (headerRead) {
                fail(e.getMessage());
            }
        } catch (SocketTimeoutException e) {
            if (headerRead) {
                fail("No data received for 30 seconds");
            }
        } catch (IOException e) {
            if (headerRead) {
                fail("Connection lost (" + describe(e) + ")");
            }
        } finally {
            Utils.closeQuietly(fileOut);
            Utils.closeQuietly(in);
            Utils.closeQuietly(out);
            closeConnection();
            // a half-received file is useless, so delete it
            if (!completed && target != null && target.exists()) {
                target.delete();
            }
        }
    }
}
