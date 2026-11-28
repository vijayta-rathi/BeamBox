package beambox.model;

import java.io.Serializable;

/**
 * One line of the transfer history.
 * It implements Serializable so a whole list of these can be written to a file
 * with ObjectOutputStream and read back the next time the app starts.
 */
public class HistoryRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String fileName;
    private final long fileSize;
    private final String type;
    private final String peer;
    private final String result;
    private final long finishedAt;

    public HistoryRecord(TransferTask task) {
        this.fileName = task.getFileName();
        this.fileSize = task.getFileSize();
        this.type = task.getType();
        this.peer = task.getPeer();
        this.result = task.getStatus().getLabel();
        this.finishedAt = System.currentTimeMillis();
    }

    public String getFileName() { return fileName; }
    public long getFileSize() { return fileSize; }
    public String getType() { return type; }
    public String getPeer() { return peer; }
    public String getResult() { return result; }
    public long getFinishedAt() { return finishedAt; }
}
