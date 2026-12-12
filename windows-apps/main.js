// Envoltorio de escritorio para las apps web de Chamos (Juegos de mesas, Litoscopio).
const { app, BrowserWindow, shell, Menu } = require("electron");
const path = require("path");
const cfg = require("./package.json");
app.setName(cfg.build.productName);
if (!app.requestSingleInstanceLock()) app.quit();
function crear() {
  Menu.setApplicationMenu(null);
  const w = new BrowserWindow({
    width: 1100, height: 800, minWidth: 360, minHeight: 500,
    title: cfg.build.productName, autoHideMenuBar: true,
    icon: path.join(__dirname, "icon.png"),
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true },
  });
  w.loadFile(path.join(__dirname, "app", "index.html"));
  w.webContents.setWindowOpenHandler(({ url }) => { if (/^https?:/i.test(url)) shell.openExternal(url); return { action: "deny" }; });
  w.webContents.on("will-navigate", (e, url) => { if (/^https?:/i.test(url)) { e.preventDefault(); shell.openExternal(url); } });
}
app.whenReady().then(crear);
app.on("second-instance", () => { const w = BrowserWindow.getAllWindows()[0]; if (w) { if (w.isMinimized()) w.restore(); w.focus(); } });
app.on("window-all-closed", () => app.quit());
