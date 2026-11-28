package beambox;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import beambox.ui.MainWindow;

/**
 * Entry point of BeamBox. It only sets the look of the windows
 * and opens the main window on the Swing thread.
 */
public class Main {

    public static void main(String[] args) {
        try {
            // use the normal Windows look instead of the default Java look
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // if this fails the default look is used, nothing to worry about
        }

        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new MainWindow().setVisible(true);
            }
        });
    }
}
