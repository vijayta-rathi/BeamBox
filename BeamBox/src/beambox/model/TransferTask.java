package beambox.model;

/**
 * Common part of every transfer (sending or receiving).
 * SendTask and ReceiveTask extend this class and write their own run() method.
 * It keeps the file name, size, progress, speed and status of one transfer.
 */
public abstract class TransferTask implements Runnable {

    /** First thing sent over the socket so the receiver knows it is talking to BeamBox. */
    public static final String PROTOCOL = "BEAMBOX1";

    /** We move the file in pieces of 8 KB. */
    protected static final int BUFFER_SIZE = 8192;

    private static int nextId = 1;

    protected final int id;
    protected String fileName;
    protected long fileSize;
    protected final String peer;
    protected final TransferListener listener;

    // volatile because the GUI thread reads these while the transfer thread writes them
    protected volatile long transferred = 0;
    protected volatile double speed = 0;      // bytes per second
    protected volatile TransferStatus status = TransferStatus.WAITING;
    protected volatile String message = "";
    protected volatile boolean cancelled = false;

    private boolean logged = false;           // true once saved in the history

    private long startTime;
    private long lastTime;
    private long lastBytes;

    public TransferTask(String fileName, long fileSize, String peer, TransferListener listener) {
        this.id = createId();
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.peer = peer;
        this.listener = listener;
    }

    // synchronized so two threads can never get the same number
    private static synchronized int createId() {
        return nextId++;
    }

    // ---- things the subclasses must provide ----

    /** "Send" or "Receive". */
    public abstract String getType();

    /** Closes the socket so a blocked read/write stops immediately. */
    protected abstract void closeConnection();

    // ---- cancel ----

    public void cancel() {
        if (isFinished()) {
            return;
        }
        cancelled = true;
        closeConnection();
    }

    // ---- helpers used by the subclasses ----

    protected void changeStatus(TransferStatus newStatus, String newMessage) {
        status = newStatus;
        message = newMessage;
        notifyListener();
    }

    /** Marks the transfer as failed, or as cancelled if the user cancelled it. */
    protected void fail(String reason) {
        if (cancelled) {
            changeStatus(TransferStatus.CANCELLED, "Cancelled by you");
        } else {
            changeStatus(TransferStatus.FAILED, reason);
        }
    }

    protected void notifyListener() {
        if (listener != null) {
            listener.onTaskUpdated(this);
        }
    }

    /** Call just before the first byte is moved. */
    protected void markStarted() {
        transferred = 0;
        startTime = System.currentTimeMillis();
        lastTime = startTime;
        lastBytes = 0;
    }

    /**
     * Call after every chunk. The speed is only recalculated twice a second,
     * otherwise the number would jump around and the GUI would be flooded.
     */
    protected void updateProgress(long totalSoFar) {
        transferred = totalSoFar;
        long now = System.currentTimeMillis();
        long elapsed = now - lastTime;
        boolean done = (totalSoFar == fileSize);

        if (elapsed >= 500 || done) {
            if (elapsed > 0 && !done) {
                speed = (totalSoFar - lastBytes) * 1000.0 / elapsed;
            }
            lastTime = now;
            lastBytes = totalSoFar;
            notifyListener();
        }
    }

    /** Call when everything is moved. Speed becomes the average of the whole transfer. */
    protected void markFinished() {
        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed < 1) {
            elapsed = 1;
        }
        speed = transferred * 1000.0 / elapsed;
    }

    /** Short readable text for an exception (some have no message). */
    protected String describe(Exception e) {
        if (e.getMessage() == null) {
            return e.getClass().getSimpleName();
        }
        return e.getMessage();
    }

    // ---- getters ----

    public int getId() { return id; }
    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public String getPeer() { return peer; }
    public long getTransferred() { return transferred; }
    public double getSpeed() { return speed; }
    public TransferStatus getStatus() { return status; }
    public String getMessage() { return message; }

    public int getPercent() {
        if (fileSize <= 0) {
            return (status == TransferStatus.COMPLETED) ? 100 : 0;
        }
        return (int) (transferred * 100 / fileSize);
    }

    public boolean isFinished() {
        return status == TransferStatus.COMPLETED
                || status == TransferStatus.FAILED
                || status == TransferStatus.CANCELLED;
    }

    public boolean isLogged() { return logged; }
    public void setLogged(boolean logged) { this.logged = logged; }
}
