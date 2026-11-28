package beambox.model;

/**
 * The network classes use this interface to tell the GUI what is happening.
 * This way the network code does not need to know anything about Swing.
 * NOTE: these methods are called from background threads.
 */
public interface TransferListener {

    /** A new transfer should appear in the table. */
    void onTaskAdded(TransferTask task);

    /** Progress, speed or status of a transfer has changed. */
    void onTaskUpdated(TransferTask task);

    /** Someone wants to send us a file. Return true to accept it. */
    boolean onIncomingRequest(String fileName, long fileSize, String senderIp);
}
