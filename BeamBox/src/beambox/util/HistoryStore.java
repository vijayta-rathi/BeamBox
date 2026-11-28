package beambox.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;

import beambox.model.HistoryRecord;

/**
 * Saves and loads the transfer history using serialization.
 * The file is kept in the user's home folder: ~/.beambox/history.dat
 */
public class HistoryStore {

    private static File getFile() {
        File folder = new File(System.getProperty("user.home"), ".beambox");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        return new File(folder, "history.dat");
    }

    @SuppressWarnings("unchecked")
    public static synchronized ArrayList<HistoryRecord> load() {
        ArrayList<HistoryRecord> list = new ArrayList<HistoryRecord>();
        File file = getFile();
        if (!file.exists()) {
            return list;
        }

        ObjectInputStream in = null;
        try {
            in = new ObjectInputStream(new FileInputStream(file));
            list = (ArrayList<HistoryRecord>) in.readObject();
        } catch (Exception e) {
            // damaged or old file: just start with an empty history
            System.err.println("Could not read history: " + e.getMessage());
        } finally {
            Utils.closeQuietly(in);
        }
        return list;
    }

    private static void save(ArrayList<HistoryRecord> list) {
        ObjectOutputStream out = null;
        try {
            out = new ObjectOutputStream(new FileOutputStream(getFile()));
            out.writeObject(list);
        } catch (IOException e) {
            System.err.println("Could not save history: " + e.getMessage());
        } finally {
            Utils.closeQuietly(out);
        }
    }

    public static synchronized void add(HistoryRecord record) {
        ArrayList<HistoryRecord> list = load();
        list.add(record);
        save(list);
    }

    public static synchronized void clear() {
        save(new ArrayList<HistoryRecord>());
    }
}
