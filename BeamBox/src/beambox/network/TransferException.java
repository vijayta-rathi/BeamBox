package beambox.network;

/** Our own exception for problems in the transfer protocol (declined file, wrong sender, etc.). */
public class TransferException extends Exception {

    private static final long serialVersionUID = 1L;

    public TransferException(String message) {
        super(message);
    }
}
