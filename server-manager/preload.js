const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('api', {
    // Server lifecycle & execution
    startServer: () => ipcRenderer.invoke('server:start'),
    stopServer: () => ipcRenderer.invoke('server:stop'),
    restartServer: () => ipcRenderer.invoke('server:restart'),
    sendCommand: (cmd) => ipcRenderer.invoke('server:command', cmd),
    getServerStatus: () => ipcRenderer.invoke('server:status'),

    // Real-time Event listeners
    onServerLog: (callback) => {
        const handler = (event, data) => callback(data);
        ipcRenderer.on('server:log', handler);
        return () => ipcRenderer.removeListener('server:log', handler);
    },
    onServerMetrics: (callback) => {
        const handler = (event, data) => callback(data);
        ipcRenderer.on('server:metrics', handler);
        return () => ipcRenderer.removeListener('server:metrics', handler);
    },
    onBuildLog: (callback) => {
        const handler = (event, data) => callback(data);
        ipcRenderer.on('build:log', handler);
        return () => ipcRenderer.removeListener('build:log', handler);
    },
    onBuildComplete: (callback) => {
        const handler = (event, data) => callback(data);
        ipcRenderer.on('build:complete', handler);
        return () => ipcRenderer.removeListener('build:complete', handler);
    },

    // Mod Manager
    getMods: () => ipcRenderer.invoke('mods:list'),
    toggleMod: (filename) => ipcRenderer.invoke('mods:toggle', filename),
    deleteMod: (filename) => ipcRenderer.invoke('mods:delete', filename),
    checkUpdateStatus: () => ipcRenderer.invoke('mods:check-updates'),

    // Deployment Pipeline
    runDeploy: (options) => ipcRenderer.invoke('deploy:run', options),

    // Server Properties
    loadProperties: () => ipcRenderer.invoke('properties:load'),
    saveProperties: (props) => ipcRenderer.invoke('properties:save', props),

    // Backups
    createBackup: (label) => ipcRenderer.invoke('backups:create', label),
    listBackups: () => ipcRenderer.invoke('backups:list'),
    restoreBackup: (filename) => ipcRenderer.invoke('backups:restore', filename),
    deleteBackup: (filename) => ipcRenderer.invoke('backups:delete', filename),

    // Config & System
    getConfig: () => ipcRenderer.invoke('config:get'),
    saveConfig: (cfg) => ipcRenderer.invoke('config:save', cfg),
    selectDirectory: (defaultPath) => ipcRenderer.invoke('system:select-dir', defaultPath),
    openFolder: (target) => ipcRenderer.invoke('system:open-folder', target)
});

