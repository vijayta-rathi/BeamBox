# BeamBox - LAN File Transfer (Java Swing)

Send files between two computers on the same network using TCP sockets.
Every computer runs the same program and can both send and receive.

## Features (as required)
| Required feature | Where it is |
|---|---|
| Select file | "Choose files..." button (`JFileChooser`, many files at once) |
| Send file | `SendTask` |
| Receive file | `ReceiverServer` + `ReceiveTask` |
| Progress bar | Progress column of the table (`ProgressRenderer`) |
| File size | Size column (`Utils.formatSize`) |
| Transfer speed | Speed column (`TransferTask.updateProgress`) |
| Transfer status | Status column (`TransferStatus` enum) |
| Multiple transfers | One thread per file, all shown in the table |

Extras: accept/decline prompt, cancel button, find devices (UDP), transfer history (serialization), choose save folder, duplicate-name protection.

## Folder structure
```
src/beambox/
  Main.java                  starts the app
  model/    TransferStatus, TransferTask (abstract), TransferListener (interface),
            Device, HistoryRecord
  network/  SendTask, ReceiveTask, ReceiverServer, DeviceFinder, TransferException
  ui/       MainWindow
  util/     Utils, AppIcon (draws the logo), HistoryStore
beambox.ico                  icon used by the installer (made from the logo)
assets/beambox-logo.png      the logo
build.bat / make-installer.bat / make-portable.bat
VIVA_NOTES.md                explanations + likely questions
```

## Step 1 - Run it
You need a **JDK** (17 or newer). Check: `javac -version`

```
java -jar BeamBox.jar          (a ready-made jar is included)
```
To compile it yourself: double-click `build.bat` (or `javac -d out @sources.txt`).
Opening the `src` folder in Eclipse/IntelliJ/NetBeans also works.

## Step 2 - Test on ONE computer first
1. Start the program **twice** (two windows).
2. Window A: click **Start receiving** (port 5050).
3. Window B: don't click Start receiving (port 5050 is already taken by A). Just send:
   Receiver IP = `127.0.0.1`, Port = `5050`, choose a file, click **Send**.
4. Watch the progress, size, speed and status. Check the Save folder (`Downloads\BeamBox`).

## Step 3 - Test on TWO computers
1. Both on the same Wi-Fi/LAN.
2. Computer 2: click **Start receiving**. Windows Firewall will ask: tick **Private networks** and Allow.
   (If it doesn't ask, allow `BeamBox`/`java` for private networks, or port 5050 TCP + 5051 UDP.)
3. Computer 1: type the IP shown under "My IP" on computer 2 (or click **Find devices**) and send.
4. Try 3 big files together, cancel one, send to a wrong IP, switch off Wi-Fi mid-transfer.

## Step 4 - Make it yours (do this before the review!)
- Change `APP_NAME` in `MainWindow.java` and the title text in `Main`/header.
- Change the colours (`NAVY`, `ORANGE` in `MainWindow`, gradient in `AppIcon`).
- Redraw the logo in `AppIcon.java`, then regenerate the icon:
  `java -cp BeamBox.jar beambox.util.AppIcon assets/beambox-logo.png`
  and convert the PNG to `beambox.ico` (e.g. any online "PNG to ICO" site, include 256x256).
- Change `--name` and `--vendor "Your Name"` in `make-installer.bat`.

## Step 5 - Build the Windows installer
1. Run `build.bat` (creates `BeamBox.jar`).
2. Install **WiX Toolset 3.x** (jpackage needs it for `.exe`), restart the terminal.
3. Run `make-installer.bat` -> installer appears in `installer\`.
4. Install it on a computer, launch from the Start menu / desktop shortcut, test again.
5. If WiX gives trouble, run `make-portable.bat` (makes `BeamBox.exe` in a folder) as a backup.

## Step 6 - Before the review
Read `VIVA_NOTES.md` and practise explaining each class in your own words.
Be ready to demo on two computers (or two windows) and to change something small live.
