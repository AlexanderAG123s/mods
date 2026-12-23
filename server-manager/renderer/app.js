// ==============================================================================
// Crafty Suite — Linear x Apple macOS Minimalist Renderer Logic
// ==============================================================================

document.addEventListener('DOMContentLoaded', () => {
    // DOM Elements - Navigation & Shell
    const navItems = document.querySelectorAll('.nav-item');
    const tabViews = document.querySelectorAll('.tab-view');
    const pageTitle = document.getElementById('page-title');

    // Sidebar server controls
    const btnSidebarStart = document.getElementById('btn-sidebar-start');
    const btnSidebarRestart = document.getElementById('btn-sidebar-restart');
    const btnSidebarStop = document.getElementById('btn-sidebar-stop');
    const sidebarStatusPill = document.getElementById('sidebar-status-pill');
    const sidebarStatusText = document.getElementById('sidebar-status-text');
    const sidebarUptimeText = document.getElementById('sidebar-uptime-text');

    // Top metrics & actions
    const valTopRam = document.getElementById('val-top-ram');
    const valTopPlayers = document.getElementById('val-top-players');
    const btnQuickDeploy = document.getElementById('btn-quick-deploy');

    // Dashboard Telemetry
    const dashStateDot = document.getElementById('dash-state-dot');
    const metricServerStatus = document.getElementById('metric-server-status');
    const metricServerPid = document.getElementById('metric-server-pid');
    const metricRamUsage = document.getElementById('metric-ram-usage');
    const metricRamBar = document.getElementById('metric-ram-bar');
    const metricPlayersCount = document.getElementById('metric-players-count');
    const metricRetroStatus = document.getElementById('metric-retro-status');
    const metricRetroSub = document.getElementById('metric-retro-sub');
    const dashboardMiniConsole = document.getElementById('dashboard-mini-console');
    const dashboardPlayersList = document.getElementById('dashboard-players-list');
    const linkGoConsole = document.getElementById('link-go-console');

    // Terminal
    const fullTerminal = document.getElementById('full-terminal');
    const terminalInput = document.getElementById('terminal-input');
    const btnSendCmd = document.getElementById('btn-send-cmd');
    const chkAutoScroll = document.getElementById('chk-autoscroll');
    const btnClearConsole = document.getElementById('btn-clear-console');
    const btnCopyConsole = document.getElementById('btn-copy-console');
    const filterTabs = document.querySelectorAll('.filter-tab');

    // Mods
    const tbodyMods = document.getElementById('tbody-mods');
    const inputSearchMods = document.getElementById('input-search-mods');
    const modsSummaryText = document.getElementById('mods-summary-text');
    const btnOpenModsFolder = document.getElementById('btn-open-mods-folder');
    const btnRefreshMods = document.getElementById('btn-refresh-mods');
    const badgeModsCount = document.getElementById('badge-mods-count');

    // Deploy
    const depRetroBuilt = document.getElementById('dep-retro-built');
    const depRetroInstalled = document.getElementById('dep-retro-installed');
    const depRetroBadge = document.getElementById('dep-retro-badge');
    const depBridgeBuilt = document.getElementById('dep-bridge-built');
    const depBridgeInstalled = document.getElementById('dep-bridge-installed');
    const depBridgeBadge = document.getElementById('dep-bridge-badge');
    const btnTriggerDeploy = document.getElementById('btn-trigger-deploy');
    const buildTerminal = document.getElementById('build-terminal');
    const btnClearBuildLog = document.getElementById('btn-clear-build-log');

    // Properties
    const propertiesForm = document.getElementById('properties-form');
    const btnSaveProperties = document.getElementById('btn-save-properties');

    // Backups
    const backupLabelInput = document.getElementById('backup-label');
    const btnCreateBackup = document.getElementById('btn-create-backup');
    const tbodyBackups = document.getElementById('tbody-backups');

    // Settings
    const cfgServerDir = document.getElementById('cfg-server-dir');
    const cfgModsDir = document.getElementById('cfg-mods-dir');
    const cfgJavaPath = document.getElementById('cfg-java-path');
    const cfgServerJar = document.getElementById('cfg-server-jar');
    const cfgMinRam = document.getElementById('cfg-min-ram');
    const cfgMaxRam = document.getElementById('cfg-max-ram');
    const cfgCustomJvm = document.getElementById('cfg-custom-jvm');
    const btnBrowseServerDir = document.getElementById('btn-browse-server-dir');
    const btnBrowseModsDir = document.getElementById('btn-browse-mods-dir');
    const btnSaveSettings = document.getElementById('btn-save-settings');

    // Toast capsule
    const toast = document.getElementById('toast');

    // Internal State
    let activeFilter = 'all';
    let commandHistory = [];
    let historyIndex = -1;
    let allMods = [];
    let currentProperties = {};

    function showToast(message, duration = 2800) {
        toast.textContent = message;
        toast.classList.add('show');
        setTimeout(() => toast.classList.remove('show'), duration);
    }

    // =========================================================================
    // 1. NAVIGATION
    // =========================================================================

    const pageTitles = {
        dashboard: 'Dashboard',
        console: 'Terminal en Vivo',
        mods: 'Gestor de Mods',
        deploy: 'Actualizaciones de Ecosistema',
        properties: 'Configuración de Servidor',
        backups: 'Puntos de Restauración',
        settings: 'Ajustes del Entorno'
    };

    function switchTab(tabId) {
        navItems.forEach(item => {
            item.classList.toggle('active', item.dataset.tab === tabId);
        });

        tabViews.forEach(view => {
            view.classList.toggle('active', view.id === `view-${tabId}`);
        });

        if (pageTitles[tabId]) {
            pageTitle.textContent = pageTitles[tabId];
        }

        // Lazy load tab data
        if (tabId === 'mods') loadMods();
        if (tabId === 'deploy') checkDeployStatus();
        if (tabId === 'properties') loadProperties();
        if (tabId === 'backups') loadBackups();
        if (tabId === 'settings') loadSettings();
    }

    navItems.forEach(item => {
        item.addEventListener('click', () => switchTab(item.dataset.tab));
    });

    if (linkGoConsole) linkGoConsole.addEventListener('click', () => switchTab('console'));
    if (btnQuickDeploy) {
        btnQuickDeploy.addEventListener('click', () => {
            switchTab('deploy');
            setTimeout(() => triggerDeploy(), 250);
        });
    }

    // =========================================================================
    // 2. SERVER METRICS & TELEMETRY
    // =========================================================================

    function formatUptime(seconds) {
        const hrs = Math.floor(seconds / 3600).toString().padStart(2, '0');
        const mins = Math.floor((seconds % 3600) / 60).toString().padStart(2, '0');
        const secs = (seconds % 60).toString().padStart(2, '0');
        return `${hrs}:${mins}:${secs}`;
    }

    function renderMetrics(data) {
        const isRunning = (data.status === 'RUNNING');
        const isStarting = (data.status === 'STARTING');
        const isStopping = (data.status === 'STOPPING');
        const statusClass = isRunning ? 'running' : isStarting ? 'starting' : 'stopped';

        // Sidebar indicators
        if (sidebarStatusPill) sidebarStatusPill.className = 'server-status-pill ' + statusClass;
        if (sidebarStatusText) sidebarStatusText.textContent = isRunning ? 'En línea' : isStarting ? 'Iniciando' : isStopping ? 'Deteniendo' : 'Detenido';

        // Dashboard Telemetry
        if (dashStateDot) dashStateDot.className = 'state-indicator-dot ' + statusClass;
        if (metricServerStatus) metricServerStatus.textContent = isRunning ? 'En línea' : isStarting ? 'Iniciando' : isStopping ? 'Deteniendo' : 'Detenido';
        if (metricServerPid) metricServerPid.textContent = data.pid ? `PID ${data.pid}` : 'Sin proceso activo';

        // Uptime
        const uptimeStr = formatUptime(data.uptime || 0);
        if (sidebarUptimeText) sidebarUptimeText.textContent = uptimeStr;

        // RAM
        const memMb = data.serverMemoryMb || 0;
        const totalMb = data.totalMemMb || 16384;
        const ramPct = Math.min(100, Math.round((memMb / totalMb) * 100));

        if (valTopRam) valTopRam.textContent = `${memMb} MB`;
        if (metricRamUsage) metricRamUsage.textContent = `${memMb} MB`;
        if (metricRamBar) metricRamBar.style.width = `${ramPct}%`;

        // Players
        const players = data.players || [];
        if (valTopPlayers) valTopPlayers.textContent = players.length;
        if (metricPlayersCount) metricPlayersCount.textContent = players.length;

        // Player Roster
        if (dashboardPlayersList) {
            if (players.length === 0) {
                dashboardPlayersList.innerHTML = '<div class="roster-empty">No hay jugadores conectados</div>';
            } else {
                dashboardPlayersList.innerHTML = players.map(p => `
                    <div class="player-item">
                        <div class="player-avatar">${escapeHtml(p.slice(0, 2).toUpperCase())}</div>
                        <span class="player-name">${escapeHtml(p)}</span>
                    </div>
                `).join('');
            }
        }
    }

    window.api.onServerMetrics((metrics) => renderMetrics(metrics));
    window.api.getServerStatus().then(renderMetrics);

    // Sidebar Power buttons
    btnSidebarStart.addEventListener('click', async () => {
        showToast('Iniciando servidor de Minecraft...');
        const res = await window.api.startServer();
        if (!res.success) showToast(res.message);
    });

    btnSidebarRestart.addEventListener('click', async () => {
        showToast('Reiniciando servidor...');
        await window.api.restartServer();
    });

    btnSidebarStop.addEventListener('click', async () => {
        showToast('Deteniendo servidor...');
        await window.api.stopServer();
    });

    // =========================================================================
    // 3. CONSOLE & TERMINAL
    // =========================================================================

    function appendLog(lineData) {
        const typeClass = lineData.type ? lineData.type.toLowerCase() : 'info';
        const formatted = `<span style="color: var(--text-dim); margin-right: 8px;">${lineData.timestamp || ''}</span>${escapeHtml(lineData.message)}`;

        // Full terminal
        const div = document.createElement('div');
        div.className = `terminal-row ${typeClass}`;
        div.dataset.type = typeClass;
        div.innerHTML = formatted;
        fullTerminal.appendChild(div);

        if (activeFilter !== 'all' && activeFilter !== typeClass) {
            div.style.display = 'none';
        }

        if (chkAutoScroll.checked) {
            fullTerminal.scrollTop = fullTerminal.scrollHeight;
        }

        // Mini console stream
        if (dashboardMiniConsole) {
            const miniDiv = document.createElement('div');
            miniDiv.className = `terminal-row ${typeClass}`;
            miniDiv.innerHTML = formatted;
            dashboardMiniConsole.appendChild(miniDiv);
            dashboardMiniConsole.scrollTop = dashboardMiniConsole.scrollHeight;

            while (dashboardMiniConsole.children.length > 50) {
                dashboardMiniConsole.removeChild(dashboardMiniConsole.firstChild);
            }
        }
    }

    function escapeHtml(text) {
        if (!text) return '';
        return String(text).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
    }

    window.api.onServerLog((line) => appendLog(line));

    // Interactive Command Execution
    async function sendCommand() {
        const cmd = terminalInput.value.trim();
        if (!cmd) return;

        commandHistory.push(cmd);
        historyIndex = commandHistory.length;
        terminalInput.value = '';

        await window.api.sendCommand(cmd);
    }

    btnSendCmd.addEventListener('click', sendCommand);
    terminalInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            sendCommand();
        } else if (e.key === 'ArrowUp') {
            if (historyIndex > 0) {
                historyIndex--;
                terminalInput.value = commandHistory[historyIndex] || '';
            }
        } else if (e.key === 'ArrowDown') {
            if (historyIndex < commandHistory.length - 1) {
                historyIndex++;
                terminalInput.value = commandHistory[historyIndex] || '';
            } else {
                historyIndex = commandHistory.length;
                terminalInput.value = '';
            }
        }
    });

    btnClearConsole.addEventListener('click', () => {
        fullTerminal.innerHTML = '';
        showToast('Consola limpia');
    });

    btnCopyConsole.addEventListener('click', () => {
        navigator.clipboard.writeText(fullTerminal.innerText);
        showToast('Logs copiados al portapapeles');
    });

    filterTabs.forEach(tab => {
        tab.addEventListener('click', () => {
            filterTabs.forEach(t => t.classList.remove('active'));
            tab.classList.add('active');
            activeFilter = tab.dataset.filter;

            const lines = fullTerminal.querySelectorAll('.terminal-row');
            lines.forEach(line => {
                if (activeFilter === 'all') {
                    line.style.display = 'block';
                } else {
                    line.style.display = (line.dataset.type === activeFilter) ? 'block' : 'none';
                }
            });
        });
    });

    // =========================================================================
    // 4. MODS MANAGEMENT
    // =========================================================================

    async function loadMods() {
        modsSummaryText.textContent = 'Escaneando mods...';
        allMods = await window.api.getMods();
        badgeModsCount.textContent = allMods.length;
        renderModsTable(allMods);
    }

    function renderModsTable(mods) {
        const query = inputSearchMods.value.toLowerCase().trim();
        const filtered = mods.filter(m => m.name.toLowerCase().includes(query) || m.filename.toLowerCase().includes(query));

        modsSummaryText.textContent = `${filtered.length} mods (${mods.filter(m => m.enabled).length} activos)`;

        if (filtered.length === 0) {
            tbodyMods.innerHTML = '<tr><td colspan="7" class="roster-empty">No se encontraron mods</td></tr>';
            return;
        }

        tbodyMods.innerHTML = filtered.map(m => `
            <tr>
                <td>
                    <label class="switch">
                        <input type="checkbox" ${m.enabled ? 'checked' : ''} data-file="${escapeHtml(m.filename)}" class="toggle-mod-chk">
                        <span class="slider"></span>
                    </label>
                </td>
                <td>
                    <span class="mod-title">${escapeHtml(m.name)}</span>
                </td>
                <td>
                    <span class="mod-file">${escapeHtml(m.filename)}</span>
                </td>
                <td style="font-family: var(--font-mono);">${m.sizeKb > 1024 ? (m.sizeKb / 1024).toFixed(1) + ' MB' : m.sizeKb + ' KB'}</td>
                <td style="font-family: var(--font-mono); color: var(--text-muted);">${m.lastModified}</td>
                <td>
                    ${m.isEcosystem ? '<span class="tag-ecosystem">Suite</span>' : '<span style="color: var(--text-dim); font-size: 11px;">Común</span>'}
                </td>
                <td style="text-align: right;">
                    <button class="btn-icon-trash btn-delete-mod" data-file="${escapeHtml(m.filename)}" title="Eliminar Mod">
                        <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path></svg>
                    </button>
                </td>
            </tr>
        `).join('');

        // Switch listeners
        tbodyMods.querySelectorAll('.toggle-mod-chk').forEach(chk => {
            chk.addEventListener('change', async (e) => {
                const filename = e.target.dataset.file;
                const res = await window.api.toggleMod(filename);
                if (res.success) {
                    showToast(`${filename} modificado`);
                    loadMods();
                } else {
                    showToast(`Error: ${res.message}`);
                }
            });
        });

        // Delete listeners
        tbodyMods.querySelectorAll('.btn-delete-mod').forEach(btn => {
            btn.addEventListener('click', async (e) => {
                const filename = e.target.dataset.file;
                if (confirm(`¿Eliminar '${filename}'?`)) {
                    const res = await window.api.deleteMod(filename);
                    if (res.success) {
                        showToast(`Mod eliminado`);
                        loadMods();
                    } else {
                        showToast(`Error: ${res.message}`);
                    }
                }
            });
        });
    }

    inputSearchMods.addEventListener('input', () => renderModsTable(allMods));
    btnRefreshMods.addEventListener('click', loadMods);
    btnOpenModsFolder.addEventListener('click', () => window.api.openFolder('mods'));

    // =========================================================================
    // 5. DEPLOYMENT & UPDATES
    // =========================================================================

    async function checkDeployStatus() {
        const status = await window.api.checkUpdateStatus();

        // Retrocraft Core
        depRetroBuilt.textContent = status.retrocraft.built || 'Sin compilar';
        depRetroInstalled.textContent = status.retrocraft.installed || 'No instalado';
        if (status.retrocraft.upToDate) {
            depRetroBadge.className = 'diff-state ok';
            depRetroBadge.textContent = 'Al Día';
        } else {
            depRetroBadge.className = 'diff-state warn';
            depRetroBadge.textContent = 'Pendiente';
        }

        // Bridge CineBloco
        depBridgeBuilt.textContent = status.bridge.built || 'Sin compilar';
        depBridgeInstalled.textContent = status.bridge.installed || 'No instalado';
        if (status.bridge.upToDate) {
            depBridgeBadge.className = 'diff-state ok';
            depBridgeBadge.textContent = 'Al Día';
        } else {
            depBridgeBadge.className = 'diff-state warn';
            depBridgeBadge.textContent = 'Pendiente';
        }
    }

    window.api.onBuildLog((line) => {
        const div = document.createElement('div');
        div.className = 'terminal-row';
        if (line.includes('[OK]')) div.className += ' info';
        else if (line.includes('[+]')) div.className += ' command';
        else if (line.includes('[ERROR]')) div.className += ' error';
        else if (line.includes('[!]')) div.className += ' warn';
        div.textContent = line;
        buildTerminal.appendChild(div);
        buildTerminal.scrollTop = buildTerminal.scrollHeight;
    });

    window.api.onBuildComplete((result) => {
        btnTriggerDeploy.disabled = false;
        btnTriggerDeploy.textContent = 'Ejecutar Actualización';
        if (result.success) {
            showToast('Actualización completada en el servidor');
        } else {
            showToast(`Error en la compilación (código ${result.code})`);
        }
        checkDeployStatus();
        loadMods();
    });

    async function triggerDeploy() {
        btnTriggerDeploy.disabled = true;
        btnTriggerDeploy.textContent = 'Actualizando...';

        const mode = document.querySelector('input[name="deployMode"]:checked').value;
        const options = {
            skipBuild: (mode === 'quick'),
            bridgeOnly: (mode === 'bridge'),
            retrocraftOnly: false
        };

        const div = document.createElement('div');
        div.className = 'terminal-row sys';
        div.textContent = `--- Pipeline iniciado: ${mode} ---`;
        buildTerminal.appendChild(div);

        await window.api.runDeploy(options);
    }

    btnTriggerDeploy.addEventListener('click', triggerDeploy);
    btnClearBuildLog.addEventListener('click', () => {
        buildTerminal.innerHTML = '<div class="terminal-row sys">Esperando orden de compilación...</div>';
    });

    // =========================================================================
    // 6. SERVER PROPERTIES
    // =========================================================================

    async function loadProperties() {
        const res = await window.api.loadProperties();
        if (!res.exists) {
            propertiesForm.innerHTML = '<div class="roster-empty">No se encontró server.properties. Inicia el servidor para generarlo automáticamente.</div>';
            return;
        }

        currentProperties = res.properties || {};

        const fields = [
            { key: 'motd', label: 'Mensaje del Día (MOTD)', type: 'text' },
            { key: 'server-port', label: 'Puerto de Red', type: 'number' },
            { key: 'max-players', label: 'Límite de Jugadores', type: 'number' },
            { key: 'difficulty', label: 'Dificultad', type: 'select', options: ['peaceful', 'easy', 'normal', 'hard'] },
            { key: 'gamemode', label: 'Modo de Juego', type: 'select', options: ['survival', 'creative', 'adventure', 'spectator'] },
            { key: 'pvp', label: 'Combate PVP', type: 'select', options: ['true', 'false'] },
            { key: 'online-mode', label: 'Verificación Online', type: 'select', options: ['true', 'false'] },
            { key: 'white-list', label: 'Lista Blanca (Whitelist)', type: 'select', options: ['false', 'true'] },
            { key: 'view-distance', label: 'Distancia de Visión (Chunks)', type: 'number' },
            { key: 'simulation-distance', label: 'Distancia de Simulación', type: 'number' },
            { key: 'allow-flight', label: 'Permitir Vuelo', type: 'select', options: ['false', 'true'] },
            { key: 'spawn-monsters', label: 'Generación de Monstruos', type: 'select', options: ['true', 'false'] }
        ];

        propertiesForm.innerHTML = fields.map(f => {
            const val = currentProperties[f.key] !== undefined ? currentProperties[f.key] : '';
            if (f.type === 'select') {
                return `
                    <div class="field-group">
                        <label class="field-label">${escapeHtml(f.label)} <code>${f.key}</code></label>
                        <select data-key="${f.key}" class="clean-input">
                            ${f.options.map(opt => `<option value="${opt}" ${opt === val ? 'selected' : ''}>${opt}</option>`).join('')}
                        </select>
                    </div>
                `;
            } else {
                return `
                    <div class="field-group">
                        <label class="field-label">${escapeHtml(f.label)} <code>${f.key}</code></label>
                        <input type="${f.type}" data-key="${f.key}" value="${escapeHtml(val)}" class="clean-input">
                    </div>
                `;
            }
        }).join('');
    }

    btnSaveProperties.addEventListener('click', async () => {
        const inputs = propertiesForm.querySelectorAll('[data-key]');
        inputs.forEach(inp => {
            currentProperties[inp.dataset.key] = inp.value;
        });

        const res = await window.api.saveProperties(currentProperties);
        if (res.success) {
            showToast('server.properties actualizado');
        } else {
            showToast(`Error: ${res.error}`);
        }
    });

    // =========================================================================
    // 7. BACKUPS
    // =========================================================================

    async function loadBackups() {
        tbodyBackups.innerHTML = '<tr><td colspan="4" class="roster-empty">Cargando backups...</td></tr>';
        const backups = await window.api.listBackups();

        if (backups.length === 0) {
            tbodyBackups.innerHTML = '<tr><td colspan="4" class="roster-empty">No hay copias de seguridad creadas</td></tr>';
            return;
        }

        tbodyBackups.innerHTML = backups.map(b => `
            <tr>
                <td><strong style="color: var(--text-primary); font-family: var(--font-mono);">${escapeHtml(b.filename)}</strong></td>
                <td style="font-family: var(--font-mono); color: var(--text-muted);">${b.date}</td>
                <td style="font-family: var(--font-mono);">${b.sizeMb} MB</td>
                <td style="text-align: right;">
                    <button class="btn-icon-trash btn-delete-backup" data-file="${escapeHtml(b.filename)}" title="Eliminar Backup">
                        <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"></path></svg>
                    </button>
                </td>
            </tr>
        `).join('');

        tbodyBackups.querySelectorAll('.btn-delete-backup').forEach(btn => {
            btn.addEventListener('click', async (e) => {
                const filename = e.target.dataset.file;
                if (confirm(`¿Eliminar '${filename}'?`)) {
                    await window.api.deleteBackup(filename);
                    loadBackups();
                    showToast('Copia eliminada');
                }
            });
        });
    }

    btnCreateBackup.addEventListener('click', async () => {
        const label = backupLabelInput.value.trim() || 'backup';
        btnCreateBackup.disabled = true;
        btnCreateBackup.textContent = 'Comprimiendo...';
        showToast('Generando copia de seguridad...');

        const res = await window.api.createBackup(label);
        btnCreateBackup.disabled = false;
        btnCreateBackup.textContent = 'Crear Backup';
        backupLabelInput.value = '';

        if (res.success) {
            showToast(`Copia creada: ${res.filename}`);
            loadBackups();
        } else {
            showToast(`Error: ${res.message}`);
        }
    });

    // =========================================================================
    // 8. SETTINGS
    // =========================================================================

    async function loadSettings() {
        const cfg = await window.api.getConfig();
        cfgServerDir.value = cfg.serverDir || '';
        cfgModsDir.value = cfg.modsDir || '';
        cfgJavaPath.value = cfg.javaPath || 'java';
        cfgServerJar.value = cfg.serverJar || 'Server.jar';
        cfgMinRam.value = cfg.minRam || 2;
        cfgMaxRam.value = cfg.maxRam || 6;
        cfgCustomJvm.value = cfg.customJvmArgs || '';
    }

    btnBrowseServerDir.addEventListener('click', async () => {
        const selected = await window.api.selectDirectory(cfgServerDir.value);
        if (selected) {
            cfgServerDir.value = selected;
            if (!cfgModsDir.value || cfgModsDir.value.includes('.minecraft')) {
                cfgModsDir.value = `${selected}\\mods`;
            }
        }
    });

    btnBrowseModsDir.addEventListener('click', async () => {
        const selected = await window.api.selectDirectory(cfgModsDir.value);
        if (selected) cfgModsDir.value = selected;
    });

    btnSaveSettings.addEventListener('click', async () => {
        const newCfg = {
            serverDir: cfgServerDir.value.trim(),
            modsDir: cfgModsDir.value.trim(),
            javaPath: cfgJavaPath.value.trim() || 'java',
            serverJar: cfgServerJar.value.trim() || 'Server.jar',
            minRam: cfgMinRam.value.trim() || '2',
            maxRam: cfgMaxRam.value.trim() || '6',
            customJvmArgs: cfgCustomJvm.value.trim()
        };

        const res = await window.api.saveConfig(newCfg);
        if (res.success) {
            showToast('Ajustes guardados');
        } else {
            showToast(`Error: ${res.error}`);
        }
    });

    // Initial load
    loadMods();
});
