// Chamos para Windows. Por BENSHALYAHU, el hebreo de Venezuela.
// Cliente de escritorio basado en Element Web (AGPL-3.0) y el protocolo Matrix.
const { app, BrowserWindow, shell, protocol, net, session, Menu, dialog, nativeImage } = require('electron');
const path = require('path');
const { pathToFileURL } = require('url');
const fs = require('fs');

protocol.registerSchemesAsPrivileged([
  { scheme: 'chamos', privileges: { standard: true, secure: true, supportFetchAPI: true, corsEnabled: true, stream: true, allowServiceWorkers: false } },
]);

if (!app.requestSingleInstanceLock()) { app.quit(); }

let ventana = null;
const raiz = path.join(__dirname, 'webapp');

function acercaDe() {
  dialog.showMessageBox(ventana, {
    type: 'none',
    title: 'Acerca de Chamos',
    message: process.platform === 'linux' ? 'Chamos para Linux' : 'Chamos para Windows',
    detail: 'BENSHALYAHU, el hebreo de Venezuela.\n\nBasado en Element Web (AGPL-3.0) y el protocolo Matrix.',
    icon: nativeImage.createFromPath(path.join(__dirname, 'sello.png')).resize({ width: 128, height: 128 }),
    buttons: ['Cerrar'],
  });
}

function crearVentana() {
  Menu.setApplicationMenu(Menu.buildFromTemplate([
    { label: 'Chamos', submenu: [
      { label: 'Acerca de Chamos', click: acercaDe },
      { type: 'separator' },
      { label: 'Salir', role: 'quit' },
    ] },
  ]));
  ventana = new BrowserWindow({
    width: 1200, height: 800, minWidth: 800, minHeight: 560,
    title: 'Chamos',
    icon: path.join(__dirname, 'build', process.platform === 'win32' ? 'icon.ico' : 'icon.png'),
    backgroundColor: '#101418',
    autoHideMenuBar: true,
    webPreferences: { contextIsolation: true, nodeIntegration: false, sandbox: true, spellcheck: true },
  });
  ventana.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:/i.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
  ventana.webContents.on('will-navigate', (e, url) => {
    if (!url.startsWith('chamos://')) { e.preventDefault(); if (/^https?:/i.test(url)) shell.openExternal(url); }
  });
  ventana.loadURL('chamos://app/index.html');
  ventana.on('page-title-updated', (e) => { e.preventDefault(); });
}

app.whenReady().then(() => {
  protocol.handle('chamos', (req) => {
    let ruta = decodeURIComponent(new URL(req.url).pathname);
    if (ruta === '/' || ruta === '') ruta = '/index.html';
    let archivo = path.normalize(path.join(raiz, ruta));
    if (!archivo.startsWith(raiz)) return new Response('Prohibido', { status: 403 });
    if (!fs.existsSync(archivo) || fs.statSync(archivo).isDirectory()) archivo = path.join(raiz, 'index.html');
    return net.fetch(pathToFileURL(archivo).toString());
  });
  // Permisos para llamadas (micrófono y cámara), notificaciones y portapapeles
  session.defaultSession.setPermissionRequestHandler((wc, permiso, cb) => {
    cb(['media', 'notifications', 'clipboard-read', 'clipboard-sanitized-write', 'fullscreen'].includes(permiso));
  });
  crearVentana();
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) crearVentana(); });
});

app.on('second-instance', () => { if (ventana) { if (ventana.isMinimized()) ventana.restore(); ventana.focus(); } });
app.on('window-all-closed', () => { app.quit(); });
