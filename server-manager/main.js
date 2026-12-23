// =============================================================================
// Auto-bootstrap: Clear ELECTRON_RUN_AS_NODE if launched from parent IDE / Node
// =============================================================================
const electron = require('electron');
if (typeof electron === 'string') {
    const { spawn } = require('child_process');
    const cleanEnv = Object.assign({}, process.env);
    delete cleanEnv.ELECTRON_RUN_AS_NODE;

    const child = spawn(electron, [__dirname], {
        env: cleanEnv,
        stdio: 'ignore',
        detached: true
    });
    child.unref();
    process.exit(0);
}

const { app, BrowserWindow, ipcMain, dialog, shell } = electron;
const path = require('path');
const fs = require('fs');
const { spawn, exec } = require('child_process');
const os = require('os');

let mainWindow = null;
let serverProcess = null;
let serverStatus = 'STOPPED'; // STOPPED, STARTING, RUNNING, STOPPING
let serverStartTime = null;
let onlinePlayers = new Set();
let metricsTimer = null;

// Config file path
const CONFIG_FILE = path.join(__dirname, 'manager-config.json');

function loadConfig() {
    const defaultServerDir = path.join(process.env.APPDATA || '', '.minecraft', 'versions', 'Server');
    const defaultModsDir = path.join(defaultServerDir, 'mods');
    const defaultRepoRoot = path.resolve(__dirname, '..');

    const defaults = {
        serverDir: defaultServerDir,
        modsDir: defaultModsDir,
        repoRoot: defaultRepoRoot,
        javaPath: 'java',
        minRam: '2',
        maxRam: '6',
        serverJar: 'Server.jar',
        customJvmArgs: '-XX:+UseG1GC -XX:+ParallelRefProcEnabled'
    };

    try {
        if (fs.existsSync(CONFIG_FILE)) {
            const data = JSON.parse(fs.readFileSync(CONFIG_FILE, 'utf8'));
            return { ...defaults, ...data };
        }
    } catch (err) {
        console.error('Error loading config:', err);
    }
    return defaults;
}

function saveConfig(cfg) {
    try {
        fs.writeFileSync(CONFIG_FILE, JSON.stringify(cfg, null, 2), 'utf8');
        return { success: true };
    } catch (err) {
        return { success: false, error: err.message };
    }
}

let currentConfig = loadConfig();

function createWindow() {
    mainWindow = new BrowserWindow({
        width: 1240,
        height: 840,
        minWidth: 1000,
        minHeight: 680,
        title: 'Crafty Mod & Server Manager - Retrocraft Ecosystem',
        backgroundColor: '#0A0C10',
        autoHideMenuBar: true,
        show: true,
        webPreferences: {
            preload: path.join(__dirname, 'preload.js'),
            contextIsolation: true,
            nodeIntegration: false
        }
    });

    mainWindow.loadFile(path.join(__dirname, 'renderer', 'index.html'));

    mainWindow.once('ready-to-show', () => {
        mainWindow.show();
        mainWindow.focus();
    });

    mainWindow.on('closed', () => {
        mainWindow = null;
    });
}

app.whenReady().then(() => {
    createWindow();

    app.on('activate', () => {
        if (BrowserWindow.getAllWindows().length === 0) createWindow();
    });
});

app.on('window-all-closed', () => {
    if (serverProcess) {
        clearInterval(metricsTimer);
    }
    if (process.platform !== 'darwin') app.quit();
});

// =============================================================================
// SERVER PROCESS CONTROLLER
// =============================================================================

function broadcastLog(line, type = 'INFO') {
    if (mainWindow && !mainWindow.isDestroyed()) {
        mainWindow.webContents.send('server:log', {
            timestamp: new Date().toLocaleTimeString(),
            message: line,
            type: type
        });
    }
}

function updateServerStatus(newStatus) {
    serverStatus = newStatus;
    if (mainWindow && !mainWindow.isDestroyed()) {
        mainWindow.webContents.send('server:metrics', getServerMetrics());
    }
}

function getServerMetrics() {
    let uptimeSec = 0;
    if (serverStartTime && serverStatus === 'RUNNING') {
        uptimeSec = Math.floor((Date.now() - serverStartTime) / 1000);
    }

    return {
        status: serverStatus,
        pid: serverProcess ? serverProcess.pid : null,
        uptime: uptimeSec,
        players: Array.from(onlinePlayers),
        totalMemMb: Math.round(os.totalmem() / (1024 * 1024)),
        freeMemMb: Math.round(os.freemem() / (1024 * 1024)),
        serverMemoryMb: 0,
        serverCpu: 0
    };
}

function pollMetrics() {
    if (!serverProcess || serverStatus !== 'RUNNING') return;

    // Query process memory on Windows
    exec(`powershell -NoProfile -Command "Get-Process -Id ${serverProcess.pid} -ErrorAction SilentlyContinue | Select-Object -ExpandProperty WorkingSet64"`, (err, stdout) => {
        if (!err && stdout && stdout.trim()) {
            const bytes = parseInt(stdout.trim(), 10);
            if (!isNaN(bytes)) {
                const memMb = Math.round(bytes / (1024 * 1024));
                const metrics = getServerMetrics();
                metrics.serverMemoryMb = memMb;
                if (mainWindow && !mainWindow.isDestroyed()) {
                    mainWindow.webContents.send('server:metrics', metrics);
                }
            }
        }
    });
}

function startMinecraftServer() {
    if (serverProcess) {
        return { success: false, message: 'El servidor ya está en ejecución.' };
    }

    currentConfig = loadConfig();
    const serverDir = currentConfig.serverDir;

    if (!fs.existsSync(serverDir)) {
        return { success: false, message: `El directorio del servidor no existe: ${serverDir}` };
    }

    // Identify jar or startup batch
    let jarName = currentConfig.serverJar || 'Server.jar';
    let jarPath = path.join(serverDir, jarName);

    // Fallbacks if specified jar not found
    if (!fs.existsSync(jarPath)) {
        const files = fs.readdirSync(serverDir);
        const jarFound = files.find(f => f.toLowerCase().endsWith('.jar') && !f.toLowerCase().includes('installer'));
        if (jarFound) {
            jarName = jarFound;
            jarPath = path.join(serverDir, jarName);
        } else {
            return { success: false, message: `No se encontró ningún archivo .jar ejecutable en ${serverDir}` };
        }
    }

    // Build JVM args
    const args = [];
    if (currentConfig.minRam) args.push(`-Xms${currentConfig.minRam}G`);
    if (currentConfig.maxRam) args.push(`-Xmx${currentConfig.maxRam}G`);
    if (currentConfig.customJvmArgs) {
        currentConfig.customJvmArgs.split(' ').forEach(a => {
            if (a.trim()) args.push(a.trim());
        });
    }
    args.push('-jar', jarName, 'nogui');

    broadcastLog(`Iniciando servidor con comando: ${currentConfig.javaPath} ${args.join(' ')}`, 'SYSTEM');
    updateServerStatus('STARTING');
    onlinePlayers.clear();

    try {
        serverProcess = spawn(currentConfig.javaPath, args, {
            cwd: serverDir,
            shell: true
        });

        serverStartTime = Date.now();

        serverProcess.stdout.on('data', (chunk) => {
            const text = chunk.toString();
            text.split(/\r?\n/).forEach(line => {
                if (!line.trim()) return;

                let level = 'INFO';
                if (/WARN/i.test(line)) level = 'WARN';
                if (/ERROR|FATAL|Exception/i.test(line)) level = 'ERROR';

                // Detect ready state
                if (/Done \(|For help, type "help"|Server started/i.test(line)) {
                    updateServerStatus('RUNNING');
                }

                // Detect player join
                const joinMatch = line.match(/(?:\[Server thread\/INFO\]:\s*)?([a-zA-Z0-9_]{2,16})\s+(?:joined the game|connected)/i);
                if (joinMatch && joinMatch[1]) {
                    onlinePlayers.add(joinMatch[1]);
                    updateServerStatus(serverStatus);
                }

                // Detect player leave
                const leaveMatch = line.match(/(?:\[Server thread\/INFO\]:\s*)?([a-zA-Z0-9_]{2,16})\s+(?:left the game|disconnected)/i);
                if (leaveMatch && leaveMatch[1]) {
                    onlinePlayers.delete(leaveMatch[1]);
                    updateServerStatus(serverStatus);
                }

                broadcastLog(line, level);
            });
        });

        serverProcess.stderr.on('data', (chunk) => {
            const text = chunk.toString();
            text.split(/\r?\n/).forEach(line => {
                if (line.trim()) broadcastLog(line, 'ERROR');
            });
        });

        serverProcess.on('close', (code) => {
            broadcastLog(`Servidor detenido con código de salida: ${code}`, 'SYSTEM');
            serverProcess = null;
            serverStartTime = null;
            onlinePlayers.clear();
            updateServerStatus('STOPPED');
            if (metricsTimer) clearInterval(metricsTimer);
        });

        // Start periodic metrics polling
        if (metricsTimer) clearInterval(metricsTimer);
        metricsTimer = setInterval(pollMetrics, 2500);

        return { success: true, message: 'Iniciando servidor...' };
    } catch (err) {
        updateServerStatus('STOPPED');
        return { success: false, message: `Error al iniciar: ${err.message}` };
    }
}

function stopMinecraftServer() {
    if (!serverProcess) {
        return { success: false, message: 'El servidor no está en ejecución.' };
    }
    updateServerStatus('STOPPING');
    broadcastLog('Enviando comando "stop" al servidor...', 'SYSTEM');
    try {
        serverProcess.stdin.write('stop\n');
        // Force kill fallback after 20s if hung
        setTimeout(() => {
            if (serverProcess) {
                broadcastLog('El servidor no respondió en 20s. Forzando terminación...', 'WARN');
                serverProcess.kill();
            }
        }, 20000);
        return { success: true, message: 'Deteniendo servidor...' };
    } catch (err) {
        return { success: false, message: `Error al enviar stop: ${err.message}` };
    }
}

// =============================================================================
// IPC HANDLERS
// =============================================================================

ipcMain.handle('server:start', () => startMinecraftServer());
ipcMain.handle('server:stop', () => stopMinecraftServer());
ipcMain.handle('server:restart', async () => {
    stopMinecraftServer();
    // Wait until stopped, then start
    const checkInterval = setInterval(() => {
        if (!serverProcess) {
            clearInterval(checkInterval);
            setTimeout(() => startMinecraftServer(), 1500);
        }
    }, 1000);
    return { success: true, message: 'Reiniciando servidor...' };
});

ipcMain.handle('server:command', (event, cmd) => {
    if (!serverProcess) return { success: false, message: 'Servidor apagado' };
    try {
        serverProcess.stdin.write(cmd + '\n');
        broadcastLog(`> ${cmd}`, 'COMMAND');
        return { success: true };
    } catch (err) {
        return { success: false, message: err.message };
    }
});

ipcMain.handle('server:status', () => getServerMetrics());

// MODS MANAGEMENT
ipcMain.handle('mods:list', async () => {
    currentConfig = loadConfig();
    const modsDir = currentConfig.modsDir;
    if (!fs.existsSync(modsDir)) {
        return [];
    }

    try {
        const files = fs.readdirSync(modsDir);
        const mods = [];

        for (const file of files) {
            const isJar = file.endsWith('.jar');
            const isDisabled = file.endsWith('.jar.disabled');

            if (isJar || isDisabled) {
                const fullPath = path.join(modsDir, file);
                const stats = fs.statSync(fullPath);
                const nameLower = file.toLowerCase();

                const isEcosystem = nameLower.includes('retrocraft') || 
                                    nameLower.includes('cinebloco') || 
                                    nameLower.includes('mobilenetworks') ||
                                    nameLower.includes('voicechat');

                mods.push({
                    filename: file,
                    name: file.replace('.jar.disabled', '').replace('.jar', ''),
                    sizeKb: Math.round(stats.size / 1024),
                    lastModified: stats.mtime.toLocaleString(),
                    enabled: isJar,
                    isEcosystem: isEcosystem
                });
            }
        }

        return mods.sort((a, b) => {
            if (a.isEcosystem && !b.isEcosystem) return -1;
            if (!a.isEcosystem && b.isEcosystem) return 1;
            return a.name.localeCompare(b.name);
        });
    } catch (err) {
        console.error('Error listing mods:', err);
        return [];
    }
});

ipcMain.handle('mods:toggle', async (event, filename) => {
    currentConfig = loadConfig();
    const modsDir = currentConfig.modsDir;
    const oldPath = path.join(modsDir, filename);

    if (!fs.existsSync(oldPath)) return { success: false, message: 'Archivo no encontrado' };

    let newFilename = '';
    if (filename.endsWith('.jar')) {
        newFilename = filename + '.disabled';
    } else if (filename.endsWith('.jar.disabled')) {
        newFilename = filename.replace('.disabled', '');
    } else {
        return { success: false, message: 'Formato desconocido' };
    }

    try {
        fs.renameSync(oldPath, path.join(modsDir, newFilename));
        return { success: true, newFilename };
    } catch (err) {
        return { success: false, message: err.message };
    }
});

ipcMain.handle('mods:delete', async (event, filename) => {
    currentConfig = loadConfig();
    const filePath = path.join(currentConfig.modsDir, filename);
    try {
        if (fs.existsSync(filePath)) {
            fs.unlinkSync(filePath);
            return { success: true };
        }
        return { success: false, message: 'No existe el archivo' };
    } catch (err) {
        return { success: false, message: err.message };
    }
});

ipcMain.handle('mods:check-updates', async () => {
    currentConfig = loadConfig();
    const repoRoot = currentConfig.repoRoot;
    const modsDir = currentConfig.modsDir;

    const retroBuild = path.join(repoRoot, 'retrocraft', 'build', 'libs');
    const bridgeBuild = path.join(repoRoot, 'retrocraft-cinebloco', 'build', 'libs');

    let retroBuiltTime = null;
    let bridgeBuiltTime = null;

    if (fs.existsSync(retroBuild)) {
        const files = fs.readdirSync(retroBuild).filter(f => f.endsWith('.jar') && !f.includes('sources') && !f.includes('worker'));
        if (files.length > 0) {
            retroBuiltTime = fs.statSync(path.join(retroBuild, files[0])).mtime;
        }
    }

    if (fs.existsSync(bridgeBuild)) {
        const files = fs.readdirSync(bridgeBuild).filter(f => f.endsWith('.jar') && !f.includes('sources'));
        if (files.length > 0) {
            bridgeBuiltTime = fs.statSync(path.join(bridgeBuild, files[0])).mtime;
        }
    }

    // Check installed
    let retroInstalledTime = null;
    let bridgeInstalledTime = null;

    if (fs.existsSync(modsDir)) {
        const files = fs.readdirSync(modsDir);
        const rFile = files.find(f => f.startsWith('retrocraft-1.') && !f.includes('cinebloco'));
        if (rFile) retroInstalledTime = fs.statSync(path.join(modsDir, rFile)).mtime;

        const bFile = files.find(f => f.startsWith('retrocraft-cinebloco'));
        if (bFile) bridgeInstalledTime = fs.statSync(path.join(modsDir, bFile)).mtime;
    }

    return {
        retrocraft: {
            built: retroBuiltTime ? retroBuiltTime.toLocaleString() : null,
            installed: retroInstalledTime ? retroInstalledTime.toLocaleString() : null,
            upToDate: retroBuiltTime && retroInstalledTime && retroInstalledTime >= retroBuiltTime
        },
        bridge: {
            built: bridgeBuiltTime ? bridgeBuiltTime.toLocaleString() : null,
            installed: bridgeInstalledTime ? bridgeInstalledTime.toLocaleString() : null,
            upToDate: bridgeBuiltTime && bridgeInstalledTime && bridgeInstalledTime >= bridgeBuiltTime
        }
    };
});

// RUN DEPLOYMENT PIPELINE
ipcMain.handle('deploy:run', async (event, options = {}) => {
    currentConfig = loadConfig();
    const repoRoot = currentConfig.repoRoot;
    const deployScript = path.join(repoRoot, 'deploy.ps1');

    if (!fs.existsSync(deployScript)) {
        return { success: false, message: `No se encontró deploy.ps1 en ${repoRoot}` };
    }

    const args = ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', deployScript];
    if (options.skipBuild) args.push('-SkipBuild');
    if (options.bridgeOnly) args.push('-BridgeOnly');
    if (options.retrocraftOnly) args.push('-RetrocraftOnly');
    if (currentConfig.modsDir) {
        args.push('-Destination', currentConfig.modsDir);
    }

    return new Promise((resolve) => {
        const deployProcess = spawn('powershell.exe', args, { cwd: repoRoot });

        deployProcess.stdout.on('data', (data) => {
            const text = data.toString();
            text.split(/\r?\n/).forEach(line => {
                if (line.trim() && mainWindow && !mainWindow.isDestroyed()) {
                    mainWindow.webContents.send('build:log', line);
                }
            });
        });

        deployProcess.stderr.on('data', (data) => {
            const text = data.toString();
            text.split(/\r?\n/).forEach(line => {
                if (line.trim() && mainWindow && !mainWindow.isDestroyed()) {
                    mainWindow.webContents.send('build:log', `[ERROR] ${line}`);
                }
            });
        });

        deployProcess.on('close', (code) => {
            const success = (code === 0);
            if (mainWindow && !mainWindow.isDestroyed()) {
                mainWindow.webContents.send('build:complete', { success, code });
            }
            resolve({ success, code });
        });
    });
});

// SERVER PROPERTIES
ipcMain.handle('properties:load', async () => {
    currentConfig = loadConfig();
    const propPath = path.join(currentConfig.serverDir, 'server.properties');

    if (!fs.existsSync(propPath)) {
        return { exists: false, raw: '', properties: {} };
    }

    try {
        const raw = fs.readFileSync(propPath, 'utf8');
        const properties = {};
        raw.split(/\r?\n/).forEach(line => {
            const trimmed = line.trim();
            if (trimmed && !trimmed.startsWith('#') && trimmed.includes('=')) {
                const idx = trimmed.indexOf('=');
                const key = trimmed.substring(0, idx).trim();
                const val = trimmed.substring(idx + 1).trim();
                properties[key] = val;
            }
        });
        return { exists: true, raw, properties };
    } catch (err) {
        return { exists: false, error: err.message };
    }
});

ipcMain.handle('properties:save', async (event, props) => {
    currentConfig = loadConfig();
    const propPath = path.join(currentConfig.serverDir, 'server.properties');

    try {
        let content = '# Minecraft server properties\n# Modified by Crafty Mod & Server Manager\n';
        for (const [key, val] of Object.entries(props)) {
            content += `${key}=${val}\n`;
        }
        fs.writeFileSync(propPath, content, 'utf8');
        return { success: true };
    } catch (err) {
        return { success: false, error: err.message };
    }
});

// BACKUPS
ipcMain.handle('backups:list', async () => {
    currentConfig = loadConfig();
    const backupDir = path.join(currentConfig.serverDir, 'backups');
    if (!fs.existsSync(backupDir)) return [];

    try {
        const files = fs.readdirSync(backupDir).filter(f => f.endsWith('.zip'));
        return files.map(f => {
            const stats = fs.statSync(path.join(backupDir, f));
            return {
                filename: f,
                sizeMb: Math.round((stats.size / (1024 * 1024)) * 10) / 10,
                date: stats.mtime.toLocaleString()
            };
        }).sort((a, b) => b.date.localeCompare(a.date));
    } catch (err) {
        return [];
    }
});

ipcMain.handle('backups:create', async (event, label = 'backup') => {
    currentConfig = loadConfig();
    const serverDir = currentConfig.serverDir;
    const backupDir = path.join(serverDir, 'backups');

    if (!fs.existsSync(backupDir)) {
        fs.mkdirSync(backupDir, { recursive: true });
    }

    const timestamp = new Date().toISOString().replace(/[:.]/g, '-').slice(0, 19);
    const safeLabel = label.replace(/[^a-zA-Z0-9_-]/g, '_');
    const zipName = `world_${safeLabel}_${timestamp}.zip`;
    const zipPath = path.join(backupDir, zipName);

    // Identify target world/saves folder
    let worldFolder = path.join(serverDir, 'world');
    if (!fs.existsSync(worldFolder)) {
        worldFolder = path.join(serverDir, 'saves');
    }

    if (!fs.existsSync(worldFolder)) {
        return { success: false, message: 'No se encontró la carpeta world o saves para respaldar.' };
    }

    const cmd = `powershell -NoProfile -Command "Compress-Archive -Path '${worldFolder}' -DestinationPath '${zipPath}' -Force"`;
    return new Promise((resolve) => {
        exec(cmd, (err) => {
            if (err) resolve({ success: false, message: err.message });
            else resolve({ success: true, filename: zipName });
        });
    });
});

ipcMain.handle('backups:delete', async (event, filename) => {
    currentConfig = loadConfig();
    const backupPath = path.join(currentConfig.serverDir, 'backups', filename);
    try {
        if (fs.existsSync(backupPath)) {
            fs.unlinkSync(backupPath);
            return { success: true };
        }
        return { success: false, message: 'No existe' };
    } catch (err) {
        return { success: false, message: err.message };
    }
});

// CONFIG & SYSTEM
ipcMain.handle('config:get', () => loadConfig());
ipcMain.handle('config:save', (event, cfg) => {
    currentConfig = { ...loadConfig(), ...cfg };
    return saveConfig(currentConfig);
});

ipcMain.handle('system:select-dir', async (event, defaultPath) => {
    const result = await dialog.showOpenDialog(mainWindow, {
        properties: ['openDirectory'],
        defaultPath: defaultPath || process.cwd()
    });
    if (!result.canceled && result.filePaths.length > 0) {
        return result.filePaths[0];
    }
    return null;
});

ipcMain.handle('system:open-folder', (event, targetPath) => {
    currentConfig = loadConfig();
    let folder = targetPath;
    if (targetPath === 'mods') folder = currentConfig.modsDir;
    if (targetPath === 'server') folder = currentConfig.serverDir;
    if (targetPath === 'backups') folder = path.join(currentConfig.serverDir, 'backups');

    if (fs.existsSync(folder)) {
        shell.openPath(folder);
        return { success: true };
    }
    return { success: false, message: 'Carpeta no existe' };
});

