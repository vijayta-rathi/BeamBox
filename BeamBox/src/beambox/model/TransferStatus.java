package beambox.model;

/** All the states a transfer can be in. */
public enum TransferStatus {
    WAITING("Waiting"),
    CONNECTING("Connecting"),
    TRANSFERRING("Transferring"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    private final String label;

    TransferStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
