package beambox.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.net.BindException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import beambox.model.Device;
import beambox.model.HistoryRecord;
import beambox.model.TransferListener;
import beambox.model.TransferStatus;
import beambox.model.TransferTask;
import beambox.network.DeviceFinder;
import beambox.network.ReceiverServer;
import beambox.network.SendTask;
import beambox.util.AppIcon;
import beambox.util.HistoryStore;
import beambox.util.Utils;

/**
 * The main window of BeamBox.
 *
 * It implements TransferListener, so the sending and receiving threads can
 * report to it. Those threads are NOT allowed to touch Swing components
 * directly, so every update is wrapped in SwingUtilities.invokeLater(),
 * which runs the code safely on the Swing (event) thread.
 */
public class MainWindow extends JFrame implements TransferListener {

    private static final long serialVersionUID = 1L;

    private static final String APP_NAME = "BeamBox";
private static final Color NAVY = new Color(0x134E4A);    // header (deep teal)
private static final Color ORANGE = new Color(0xFACC15);  // progress bars (yellow)

    // send panel
    private JTextField ipField;
    private JTextField sendPortField;
    private JLabel selectedLabel;
    private JButton findButton;
    private JButton browseButton;
    private JButton sendButton;

    // receive panel
    private JLabel myIpLabel;
    private JTextField receivePortField;
    private JLabel folderLabel;
    private JButton folderButton;
    private JCheckBox askCheck;
    private JButton listenButton;
    private JLabel listenStatusLabel;

    // transfers table
    private DefaultTableModel tableModel;
    private JTable table;
    private JButton cancelButton;
    private JButton clearButton;
    private JButton historyButton;
    private JLabel summaryLabel;

    // data
    private final ArrayList<File> selectedFiles = new ArrayList<File>();
    private final HashMap<Integer, TransferTask> tasks = new HashMap<Integer, TransferTask>();
    private File saveFolder;
    private ReceiverServer server;
    private DeviceFinder finder;

    public MainWindow() {
        super(APP_NAME + " - LAN File Transfer");

        saveFolder = new File(System.getProperty("user.home"), "Downloads" + File.separator + "BeamBox");

        // window icon (also used in the taskbar)
        ArrayList<java.awt.Image> icons = new ArrayList<java.awt.Image>();
        icons.add(AppIcon.create(16));
        icons.add(AppIcon.create(32));
        icons.add(AppIcon.create(64));
        setIconImages(icons);

        buildScreen();
        addListeners();
        updateSummary();

        setSize(1000, 660);
        setMinimumSize(new Dimension(900, 560));
        setLocationRelativeTo(null);

        // we decide ourselves what happens on close (see exitApp)
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                exitApp();
            }
        });
    }

    // =====================================================================
    //  Building the screen
    // =====================================================================

    private void buildScreen() {
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.add(buildHeader(), BorderLayout.NORTH);

        JPanel middle = new JPanel(new BorderLayout(0, 10));
        middle.setBorder(new EmptyBorder(0, 12, 12, 12));

        JPanel top = new JPanel(new GridLayout(1, 2, 12, 0));
        top.add(buildSendPanel());
        top.add(buildReceivePanel());
        middle.add(top, BorderLayout.NORTH);
        middle.add(buildTransfersPanel(), BorderLayout.CENTER);

        content.add(middle, BorderLayout.CENTER);
        setContentPane(content);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel logo = new JLabel(new ImageIcon(AppIcon.create(48)));

        JLabel title = new JLabel(APP_NAME);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Send files between computers on the same network");
        subtitle.setForeground(new Color(0xC7D2FE));

        JPanel texts = new JPanel(new GridLayout(2, 1));
        texts.setOpaque(false);
        texts.add(title);
        texts.add(subtitle);

        header.add(logo, BorderLayout.WEST);
        header.add(texts, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildSendPanel() {
        ipField = new JTextField();
        sendPortField = new JTextField("5050");
        findButton = new JButton("Find devices");
        browseButton = new JButton("Choose files...");
        selectedLabel = new JLabel("No file selected");
        sendButton = new JButton("Send");
        sendButton.setFont(sendButton.getFont().deriveFont(Font.BOLD));

        JLabel tip = new JLabel("Both computers must be on the same network.");
        tip.setForeground(Color.GRAY);

        JPanel panel = new JPanel(new GridLayout(5, 1, 0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Send files"));
        panel.add(makeRow("Receiver IP:", ipField, findButton));
        panel.add(makeRow("Port:", sendPortField, null));
        panel.add(makeRow("Files:", selectedLabel, browseButton));
        panel.add(makeRow("", tip, sendButton));
        panel.add(new JLabel());
        return panel;
    }

    private JPanel buildReceivePanel() {
        myIpLabel = new JLabel(Utils.getLocalIp());
        myIpLabel.setFont(myIpLabel.getFont().deriveFont(Font.BOLD));
        receivePortField = new JTextField("5050");
        folderLabel = new JLabel(saveFolder.getAbsolutePath());
        folderLabel.setToolTipText(saveFolder.getAbsolutePath());
        folderButton = new JButton("Change...");
        askCheck = new JCheckBox("Ask me before accepting a file");
        listenStatusLabel = new JLabel("Not receiving");
        listenButton = new JButton("Start receiving");
        listenButton.setFont(listenButton.getFont().deriveFont(Font.BOLD));

        JPanel panel = new JPanel(new GridLayout(5, 1, 0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Receive files"));
        panel.add(makeRow("My IP:", myIpLabel, null));
        panel.add(makeRow("Port:", receivePortField, null));
        panel.add(makeRow("Save to:", folderLabel, folderButton));
        panel.add(makeRow("", askCheck, null));
        panel.add(makeRow("Status:", listenStatusLabel, listenButton));
        return panel;
    }

    private JPanel buildTransfersPanel() {
        String[] columns = {"#", "File", "Direction", "Size", "Progress", "Speed", "Status", "Peer"};

        // a table model where the user cannot edit cells by double clicking
        tableModel = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(4).setCellRenderer(new ProgressRenderer());

        int[] widths = {35, 230, 70, 80, 150, 90, 220, 110};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        cancelButton = new JButton("Cancel selected");
        clearButton = new JButton("Clear finished");
        historyButton = new JButton("History");
        summaryLabel = new JLabel();

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(clearButton);
        buttons.add(historyButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.WEST);
        bottom.add(summaryLabel, BorderLayout.EAST);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Transfers"));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    /** One line of a form: a label on the left, something in the middle, maybe a button on the right. */
    private JPanel makeRow(String labelText, Component middle, Component right) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        JLabel label = new JLabel(labelText);
        label.setPreferredSize(new Dimension(80, 24));
        row.add(label, BorderLayout.WEST);
        row.add(middle, BorderLayout.CENTER);
        if (right != null) {
            row.add(right, BorderLayout.EAST);
        }
        return row;
    }

    // =====================================================================
    //  Button actions (anonymous inner classes)
    // =====================================================================

    private void addListeners() {
        browseButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                chooseFiles();
            }
        });
        sendButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                sendFiles();
            }
        });
        findButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                findDevices();
            }
        });
        folderButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                chooseFolder();
            }
        });
        listenButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                toggleListening();
            }
        });
        cancelButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                cancelSelected();
            }
        });
        clearButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                clearFinished();
            }
        });
        historyButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                showHistory();
            }
        });
    }

    // ---------------- sending ----------------

    private void chooseFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose the files to send");
        chooser.setMultiSelectionEnabled(true);

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        selectedFiles.clear();
        long totalSize = 0;
        File[] picked = chooser.getSelectedFiles();
        for (int i = 0; i < picked.length; i++) {
            if (picked[i].isFile()) {          // folders cannot be sent
                selectedFiles.add(picked[i]);
                totalSize = totalSize + picked[i].length();
            }
        }
        showSelection(totalSize);
    }

    private void showSelection(long totalSize) {
        if (selectedFiles.isEmpty()) {
            selectedLabel.setText("No file selected");
        } else if (selectedFiles.size() == 1) {
            File f = selectedFiles.get(0);
            selectedLabel.setText(f.getName() + "  (" + Utils.formatSize(f.length()) + ")");
        } else {
            selectedLabel.setText(selectedFiles.size() + " files  (" + Utils.formatSize(totalSize) + ")");
        }
    }

    private void sendFiles() {
        // check everything the user typed before we do anything
        if (selectedFiles.isEmpty()) {
            showError("Please choose at least one file first.");
            return;
        }
        String host = ipField.getText().trim();
        if (host.length() == 0) {
            showError("Please type the IP address of the receiving computer.");
            return;
        }
        int port = readPort(sendPortField.getText());
        if (port < 0) {
            showError("The port must be a number between 1 and 65535.");
            return;
        }

        // one SendTask and one thread for every file
        for (int i = 0; i < selectedFiles.size(); i++) {
            File f = selectedFiles.get(i);
            if (!f.isFile() || !f.canRead()) {
                showError("Cannot read this file, it was skipped:\n" + f.getName());
                continue;
            }
            SendTask task = new SendTask(f, host, port, this);
            addRow(task);
            Thread thread = new Thread(task, "send-" + task.getId());
            thread.setDaemon(true);
            thread.start();
        }

        selectedFiles.clear();
        showSelection(0);
    }

    private void findDevices() {
        findButton.setEnabled(false);
        findButton.setText("Searching...");

        // the scan takes 2 seconds, so it must not run on the Swing thread
        Thread thread = new Thread(new Runnable() {
            public void run() {
                final ArrayList<Device> devices = DeviceFinder.scan();
                SwingUtilities.invokeLater(new Runnable() {
                    public void run() {
                        showDevices(devices);
                    }
                });
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void showDevices(ArrayList<Device> devices) {
        findButton.setEnabled(true);
        findButton.setText("Find devices");

        if (devices.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No devices found.\n\nMake sure the other computer has BeamBox open and has\n"
                    + "clicked \"Start receiving\". You can also type its IP address yourself.",
                    "Find devices", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Object choice = JOptionPane.showInputDialog(this, "Choose a device:", "Devices found",
                JOptionPane.QUESTION_MESSAGE, null, devices.toArray(), devices.get(0));
        if (choice != null) {
            Device device = (Device) choice;
            ipField.setText(device.getIp());
            sendPortField.setText(String.valueOf(device.getPort()));
        }
    }

    // ---------------- receiving ----------------

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser(saveFolder);
        chooser.setDialogTitle("Where should received files be saved?");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            saveFolder = chooser.getSelectedFile();
            folderLabel.setText(saveFolder.getAbsolutePath());
            folderLabel.setToolTipText(saveFolder.getAbsolutePath());
            if (server != null) {
                server.setFolder(saveFolder);
            }
        }
    }

    private void toggleListening() {
        if (server != null) {
            stopListening();
            return;
        }

        int port = readPort(receivePortField.getText());
        if (port < 0) {
            showError("The port must be a number between 1 and 65535.");
            return;
        }
        if (!saveFolder.isDirectory() && !saveFolder.mkdirs()) {
            showError("Could not create the save folder:\n" + saveFolder.getAbsolutePath());
            return;
        }

        try {
            server = new ReceiverServer(port, saveFolder, this);
            server.start();
        } catch (BindException e) {
            server = null;
            showError("Port " + port + " is already in use.\nClose the other program or choose another port.");
            return;
        } catch (IOException e) {
            server = null;
            showError("Could not start receiving:\n" + e.getMessage());
            return;
        }

        // discovery is a bonus feature, so if it fails the app still works
        try {
            finder = new DeviceFinder(Utils.getDeviceName(), port);
            finder.start();
        } catch (IOException e) {
            finder = null;
        }

        listenButton.setText("Stop receiving");
        listenStatusLabel.setText("Listening on port " + port);
        listenStatusLabel.setForeground(new Color(0x15803D));
        receivePortField.setEnabled(false);
    }

    private void stopListening() {
        if (server != null) {
            server.stop();
            server = null;
        }
        if (finder != null) {
            finder.stop();
            finder = null;
        }
        listenButton.setText("Start receiving");
        listenStatusLabel.setText("Not receiving");
        listenStatusLabel.setForeground(Color.BLACK);
        receivePortField.setEnabled(true);
    }

    // ---------------- table buttons ----------------

    private void cancelSelected() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "Click a transfer in the table first.",
                    APP_NAME, JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        for (int i = 0; i < rows.length; i++) {
            Integer id = (Integer) tableModel.getValueAt(rows[i], 0);
            TransferTask task = tasks.get(id);
            if (task != null && !task.isFinished()) {
                task.cancel();
            }
        }
    }

    private void clearFinished() {
        // go from the bottom to the top so removing a row does not shift the others
        for (int row = tableModel.getRowCount() - 1; row >= 0; row--) {
            Integer id = (Integer) tableModel.getValueAt(row, 0);
            TransferTask task = tasks.get(id);
            if (task == null || task.isFinished()) {
                tableModel.removeRow(row);
                tasks.remove(id);
            }
        }
        updateSummary();
    }

    private void showHistory() {
        String[] columns = {"Date", "File", "Direction", "Size", "Peer", "Result"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        SimpleDateFormat format = new SimpleDateFormat("dd MMM yyyy  HH:mm");
        ArrayList<HistoryRecord> records = HistoryStore.load();
        for (int i = records.size() - 1; i >= 0; i--) {      // newest first
            HistoryRecord r = records.get(i);
            model.addRow(new Object[] {
                format.format(new Date(r.getFinishedAt())), r.getFileName(), r.getType(),
                Utils.formatSize(r.getFileSize()), r.getPeer(), r.getResult()
            });
        }

        JTable historyTable = new JTable(model);
        historyTable.setRowHeight(24);

        JButton clearHistory = new JButton("Clear history");
        final JDialog dialog = new JDialog(this, "Transfer history", true);
        final DefaultTableModel shownModel = model;
        clearHistory.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                int answer = JOptionPane.showConfirmDialog(dialog, "Delete the whole history?",
                        APP_NAME, JOptionPane.YES_NO_OPTION);
                if (answer == JOptionPane.YES_OPTION) {
                    HistoryStore.clear();
                    shownModel.setRowCount(0);
                }
            }
        });

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(clearHistory);

        dialog.setLayout(new BorderLayout());
        dialog.add(new JScrollPane(historyTable), BorderLayout.CENTER);
        dialog.add(south, BorderLayout.SOUTH);
        dialog.setSize(760, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // =====================================================================
    //  TransferListener: called from background threads
    // =====================================================================

    public void onTaskAdded(final TransferTask task) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                addRow(task);
            }
        });
    }

    public void onTaskUpdated(final TransferTask task) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                refreshRow(task);
            }
        });
    }

    /** Called by a ReceiveTask thread. It waits here until the user has answered. */
    public boolean onIncomingRequest(final String fileName, final long fileSize, final String senderIp) {
        final boolean[] answer = new boolean[1];
        try {
            // invokeAndWait pauses this thread until the Swing thread has run the code
            SwingUtilities.invokeAndWait(new Runnable() {
                public void run() {
                    if (!askCheck.isSelected()) {
                        answer[0] = true;
                        return;
                    }
                    toFront();
                    int choice = JOptionPane.showConfirmDialog(MainWindow.this,
                            senderIp + " wants to send you:\n\n" + fileName
                            + "  (" + Utils.formatSize(fileSize) + ")\n\nDo you want to accept it?",
                            "Incoming file", JOptionPane.YES_NO_OPTION);
                    answer[0] = (choice == JOptionPane.YES_OPTION);
                }
            });
        } catch (Exception e) {
            return false;
        }
        return answer[0];
    }

    // =====================================================================
    //  Table helpers (always run on the Swing thread)
    // =====================================================================

    private void addRow(TransferTask task) {
        tasks.put(task.getId(), task);
        tableModel.addRow(new Object[] {
            Integer.valueOf(task.getId()),
            task.getFileName(),
            task.getType(),
            Utils.formatSize(task.getFileSize()),
            Integer.valueOf(task.getPercent()),
            speedText(task),
            statusText(task),
            task.getPeer()
        });
        updateSummary();
    }

    private void refreshRow(TransferTask task) {
        int row = findRow(task.getId());
        if (row < 0) {
            return;     // the row was cleared by the user
        }
        tableModel.setValueAt(task.getFileName(), row, 1);
        tableModel.setValueAt(Utils.formatSize(task.getFileSize()), row, 3);
        tableModel.setValueAt(Integer.valueOf(task.getPercent()), row, 4);
        tableModel.setValueAt(speedText(task), row, 5);
        tableModel.setValueAt(statusText(task), row, 6);

        // when a transfer ends, write it to the history (only once)
        if (task.isFinished() && !task.isLogged()) {
            task.setLogged(true);
            HistoryStore.add(new HistoryRecord(task));
        }
        updateSummary();
    }

    private int findRow(int id) {
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            Integer rowId = (Integer) tableModel.getValueAt(row, 0);
            if (rowId.intValue() == id) {
                return row;
            }
        }
        return -1;
    }

    private String statusText(TransferTask task) {
        String text = task.getStatus().getLabel();
        if (task.getMessage().length() > 0) {
            text = text + " - " + task.getMessage();
        }
        return text;
    }

    private String speedText(TransferTask task) {
        TransferStatus s = task.getStatus();
        if (s == TransferStatus.TRANSFERRING || s == TransferStatus.COMPLETED) {
            return Utils.formatSpeed(task.getSpeed());
        }
        return "-";
    }

    private void updateSummary() {
        int active = 0;
        int completed = 0;
        int failed = 0;

        // an Iterator walks through the collection one item at a time
        Iterator<TransferTask> it = tasks.values().iterator();
        while (it.hasNext()) {
            TransferTask t = it.next();
            if (t.getStatus() == TransferStatus.COMPLETED) {
                completed++;
            } else if (t.getStatus() == TransferStatus.FAILED || t.getStatus() == TransferStatus.CANCELLED) {
                failed++;
            } else {
                active++;
            }
        }
        summaryLabel.setText("Active: " + active + "     Completed: " + completed
                + "     Failed / cancelled: " + failed + "   ");
    }

    // =====================================================================
    //  Small helpers
    // =====================================================================

    /** Returns the port number, or -1 if the text is not a valid port. */
    private int readPort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            if (port >= 1 && port <= 65535) {
                return port;
            }
        } catch (NumberFormatException e) {
            // falls through to return -1
        }
        return -1;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, APP_NAME, JOptionPane.ERROR_MESSAGE);
    }

    private void exitApp() {
        int active = 0;
        Iterator<TransferTask> it = tasks.values().iterator();
        while (it.hasNext()) {
            if (!it.next().isFinished()) {
                active++;
            }
        }
        if (active > 0) {
            int answer = JOptionPane.showConfirmDialog(this,
                    active + " transfer(s) are still running.\nClosing now will cancel them. Close anyway?",
                    APP_NAME, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        stopListening();
        dispose();
        System.exit(0);
    }

    // =====================================================================
    //  Inner class: draws a progress bar inside a table cell
    // =====================================================================

    private static class ProgressRenderer extends JProgressBar implements TableCellRenderer {
        private static final long serialVersionUID = 1L;

        ProgressRenderer() {
            super(0, 100);
            setStringPainted(true);
            setForeground(ORANGE);
        }

        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            int percent = 0;
            if (value instanceof Integer) {
                percent = ((Integer) value).intValue();
            }
            setValue(percent);
            setString(percent + "%");
            return this;
        }
    }
}
