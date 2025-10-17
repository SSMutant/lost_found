# Lost & Found (Offline, Java Swing)

This is a pure-Java (Swing) desktop app for offline Lost & Found management. No external libraries are required.

Data is stored locally under `data/`:
- Items are saved as `.properties` files in `data/items/`
- Uploaded images are copied to `data/images/`

Build and run (Windows)
1) Install a JDK (17+ recommended) and ensure `java` and `javac` are in PATH.
2) Double-click `build.bat` (or run from terminal) to compile.
3) Double-click `run.bat` (or run from terminal) to start the app.

Scripts
- `build.bat`: Compiles sources into `out/`
- `run.bat`: Runs the app (builds first if needed)
- `clean.bat`: Removes `out/`

Notes
- All storage is local on disk. You can back up the entire `data/` folder.
- If you move the project, keep the `data/` folder with it.
- The app supports adding items with an optional image, searching, filtering by status, and marking items as claimed.

Login & Sign Up
- On launch, you’ll see a login dialog. Click “Sign Up” to create your first account
  (username: 3-32 chars, letters/digits/._-; password: 6+ chars).
- After logging in, your username appears in the status bar. New items you add are tagged with your username.
