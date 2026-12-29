// SAMS - Client-side UI interaction helpers (NO mock or hardcoded data)

// Apply saved theme immediately to avoid flash of wrong theme
(function () {
    const saved = localStorage.getItem('sams-theme');
    if (saved === 'dark' || saved === 'light') {
        document.documentElement.setAttribute('data-bs-theme', saved);
    }
})();

document.addEventListener('DOMContentLoaded', () => {
    // Theme Toggle
    const themeBtn = document.getElementById('themeToggle');
    const syncThemeIcon = () => {
        if (!themeBtn) return;
        const dark = document.documentElement.getAttribute('data-bs-theme') === 'dark';
        themeBtn.innerHTML = dark
            ? '<i class="bi bi-sun-fill text-warning"></i>'
            : '<i class="bi bi-moon-stars"></i>';
        themeBtn.setAttribute('title', dark ? 'Switch to light mode' : 'Switch to dark mode');
    };
    syncThemeIcon();
    themeBtn?.addEventListener('click', () => {
        const next = document.documentElement.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
        document.documentElement.setAttribute('data-bs-theme', next);
        localStorage.setItem('sams-theme', next);
        syncThemeIcon();
    });

    // Password Visibility Toggle
    document.querySelectorAll('[data-toggle-password]').forEach(btn => {
        btn.addEventListener('click', () => {
            const targetId = btn.getAttribute('data-toggle-password');
            const input = document.getElementById(targetId);
            if (!input) return;
            const isPwd = input.type === 'password';
            input.type = isPwd ? 'text' : 'password';
            const icon = btn.querySelector('i');
            if (icon) {
                icon.className = isPwd ? 'bi bi-eye-slash' : 'bi bi-eye';
            }
        });
    });

    // Mobile sidebar toggle
    const sidebar = document.getElementById('samsSidebar');
    const backdrop = document.getElementById('samsBackdrop');
    const toggleBtn = document.getElementById('sidebarToggle');

    if (toggleBtn && sidebar && backdrop) {
        toggleBtn.addEventListener('click', () => {
            sidebar.classList.toggle('show');
            backdrop.classList.toggle('show');
        });
        backdrop.addEventListener('click', () => {
            sidebar.classList.remove('show');
            backdrop.classList.remove('show');
        });
    }

    // Auto-dismiss flash alerts after 6 seconds
    document.querySelectorAll('.alert-dismissible.auto-dismiss').forEach(el => {
        setTimeout(() => {
            const bsAlert = bootstrap.Alert.getOrCreateInstance(el);
            bsAlert.close();
        }, 6000);
    });

    // Confirmation prompts on destructive or important forms
    document.querySelectorAll('form[data-confirm]').forEach(form => {
        form.addEventListener('submit', e => {
            const msg = form.getAttribute('data-confirm');
            if (msg && !window.confirm(msg)) {
                e.preventDefault();
            }
        });
    });

    // Bulk mark helpers on /attendance/mark
    document.querySelectorAll('[data-mark-all]').forEach(btn => {
        btn.addEventListener('click', () => {
            const status = btn.getAttribute('data-mark-all');
            document.querySelectorAll(`input[type="radio"][data-status="${status}"]`).forEach(radio => {
                radio.checked = true;
            });
            updateMarkCounters();
        });
    });

    const attRadios = document.querySelectorAll('.att-status-radio');
    if (attRadios.length > 0) {
        attRadios.forEach(r => r.addEventListener('change', updateMarkCounters));
        updateMarkCounters();
    }

    // Dynamic subject dropdown when class changes (uses real MongoDB API)
    document.querySelectorAll('select[data-subjects-target]').forEach(classSelect => {
        classSelect.addEventListener('change', async () => {
            const targetId = classSelect.getAttribute('data-subjects-target');
            const subjectSelect = document.getElementById(targetId);
            if (!subjectSelect) return;

            const classId = classSelect.value;
            const includeEmpty = subjectSelect.getAttribute('data-include-all') === 'true';
            const emptyLabel = subjectSelect.getAttribute('data-empty-label') || 'All Subjects';

            subjectSelect.innerHTML = '';
            const opt = document.createElement('option');
            opt.value = '';
            opt.textContent = includeEmpty ? emptyLabel : '-- Select Subject --';
            subjectSelect.appendChild(opt);

            if (!classId) return;
            try {
                const res = await fetch(`/api/classes/${encodeURIComponent(classId)}/subjects`, {
                    headers: { 'Accept': 'application/json' }
                });
                if (!res.ok) return;
                const subjects = await res.json();
                subjects.forEach(s => {
                    const o = document.createElement('option');
                    o.value = s.id;
                    o.textContent = `${s.code} - ${s.name}`;
                    subjectSelect.appendChild(o);
                });
            } catch (err) {
                console.error('Failed to load subjects for class:', err);
            }
        });
    });
});

function updateMarkCounters() {
    const p = document.querySelectorAll('.att-status-radio[data-status="PRESENT"]:checked').length;
    const l = document.querySelectorAll('.att-status-radio[data-status="LATE"]:checked').length;
    const a = document.querySelectorAll('.att-status-radio[data-status="ABSENT"]:checked').length;

    const pEl = document.getElementById('countPresent');
    const lEl = document.getElementById('countLate');
    const aEl = document.getElementById('countAbsent');
    if (pEl) pEl.textContent = p;
    if (lEl) lEl.textContent = l;
    if (aEl) aEl.textContent = a;
}

function getChartPalette() {
    const dark = document.documentElement.getAttribute('data-bs-theme') === 'dark';
    return {
        text: dark ? '#cbd5e1' : '#475569',
        grid: dark ? 'rgba(148,163,184,0.14)' : 'rgba(148,163,184,0.22)',
        border: dark ? '#111827' : '#ffffff'
    };
}

// Chart.js helpers backed exclusively by real MongoDB API data
async function loadDashboardCharts(endpoint, trendCanvasId, statusCanvasId, classCanvasId) {
    try {
        const res = await fetch(endpoint, { headers: { 'Accept': 'application/json' } });
        if (!res.ok) return;
        const data = await res.json();
        const palette = getChartPalette();

        const trendEl = document.getElementById(trendCanvasId);
        if (trendEl && data.trendPoints) {
            const ctx = trendEl.getContext('2d');
            const gradient = ctx.createLinearGradient(0, 0, 0, 260);
            gradient.addColorStop(0, 'rgba(37, 99, 235, 0.28)');
            gradient.addColorStop(1, 'rgba(6, 182, 212, 0.01)');

            new Chart(trendEl, {
                type: 'line',
                data: {
                    labels: data.trendPoints.map(p => p.label),
                    datasets: [{
                        label: 'Attendance %',
                        data: data.trendPoints.map(p => p.percentage),
                        borderColor: '#2563eb',
                        backgroundColor: gradient,
                        borderWidth: 2.5,
                        fill: true,
                        tension: 0.38,
                        pointRadius: 3.5,
                        pointHoverRadius: 6,
                        pointBackgroundColor: '#2563eb',
                        pointBorderColor: palette.border,
                        pointBorderWidth: 2
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    scales: {
                        x: {
                            ticks: { color: palette.text, font: { size: 11 } },
                            grid: { display: false }
                        },
                        y: {
                            beginAtZero: true,
                            max: 100,
                            ticks: { color: palette.text, callback: v => v + '%', font: { size: 11 } },
                            grid: { color: palette.grid }
                        }
                    },
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            backgroundColor: '#0f172a',
                            padding: 10,
                            cornerRadius: 8,
                            callbacks: {
                                label: ctx => `Attendance: ${ctx.parsed.y.toFixed(1)}%`
                            }
                        }
                    }
                }
            });
        }

        const statusEl = document.getElementById(statusCanvasId);
        if (statusEl) {
            const total = (data.todayPresent || 0) + (data.todayLate || 0) + (data.todayAbsent || 0);
            if (total === 0) {
                statusEl.parentElement.innerHTML = '<div class="empty-state py-4"><i class="bi bi-pie-chart"></i><p class="mb-0 small">No attendance recorded today yet.</p></div>';
            } else {
                new Chart(statusEl, {
                    type: 'doughnut',
                    data: {
                        labels: ['Present', 'Late', 'Absent'],
                        datasets: [{
                            data: [data.todayPresent, data.todayLate, data.todayAbsent],
                            backgroundColor: ['#059669', '#f59e0b', '#ef4444'],
                            borderWidth: 3,
                            borderColor: palette.border,
                            hoverOffset: 6
                        }]
                    },
                    options: {
                        responsive: true,
                        maintainAspectRatio: false,
                        cutout: '66%',
                        plugins: {
                            legend: {
                                position: 'bottom',
                                labels: { color: palette.text, usePointStyle: true, padding: 16 }
                            }
                        }
                    }
                });
            }
        }

        const classEl = document.getElementById(classCanvasId);
        if (classEl && data.classMetrics && data.classMetrics.length > 0) {
            new Chart(classEl, {
                type: 'bar',
                data: {
                    labels: data.classMetrics.map(c => c.label),
                    datasets: [{
                        label: 'Attendance %',
                        data: data.classMetrics.map(c => c.percentage),
                        backgroundColor: data.classMetrics.map(c =>
                            c.conducted === 0 ? '#94a3b8' : (c.percentage < (data.lowThreshold || 75) ? '#ef4444' : '#2563eb')),
                        borderRadius: 8,
                        maxBarThickness: 56
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    scales: {
                        x: {
                            ticks: { color: palette.text, font: { size: 11 } },
                            grid: { display: false }
                        },
                        y: {
                            beginAtZero: true,
                            max: 100,
                            ticks: { color: palette.text, callback: v => v + '%', font: { size: 11 } },
                            grid: { color: palette.grid }
                        }
                    },
                    plugins: {
                        legend: { display: false },
                        tooltip: {
                            backgroundColor: '#0f172a',
                            padding: 10,
                            cornerRadius: 8,
                            callbacks: {
                                label: ctx => {
                                    const m = data.classMetrics[ctx.dataIndex];
                                    return `${m.percentage.toFixed(1)}% (${m.attended}/${m.conducted})`;
                                }
                            }
                        }
                    }
                }
            });
        }
    } catch (err) {
        console.error('Error loading analytics charts:', err);
    }
}

async function loadStudentSubjectChart(canvasId) {
    const el = document.getElementById(canvasId);
    if (!el) return;
    try {
        const res = await fetch('/api/analytics/student', { headers: { 'Accept': 'application/json' } });
        if (!res.ok) return;
        const subjects = await res.json();
        const palette = getChartPalette();
        if (!subjects || subjects.length === 0) {
            el.parentElement.innerHTML = '<div class="empty-state py-4"><i class="bi bi-bar-chart"></i><p class="mb-0 small">No subject attendance data yet.</p></div>';
            return;
        }
        new Chart(el, {
            type: 'bar',
            data: {
                labels: subjects.map(s => s.subjectCode),
                datasets: [{
                    label: 'Attendance %',
                    data: subjects.map(s => s.summary.hasConductedSessions ? s.summary.percentage : 0),
                    backgroundColor: subjects.map(s =>
                        !s.summary.hasConductedSessions ? '#94a3b8' : (s.summary.lowAttendance ? '#ef4444' : '#059669')),
                    borderRadius: 8,
                    maxBarThickness: 56
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                scales: {
                    x: { ticks: { color: palette.text }, grid: { display: false } },
                    y: { beginAtZero: true, max: 100, ticks: { color: palette.text, callback: v => v + '%' }, grid: { color: palette.grid } }
                },
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        backgroundColor: '#0f172a',
                        padding: 10,
                        cornerRadius: 8,
                        callbacks: {
                            label: ctx => {
                                const s = subjects[ctx.dataIndex];
                                return s.summary.hasConductedSessions
                                    ? `${s.summary.percentage.toFixed(1)}% (${s.summary.attendedCount}/${s.summary.conductedSessions})`
                                    : 'No conducted sessions';
                            }
                        }
                    }
                }
            }
        });
    } catch (err) {
        console.error('Error loading student chart:', err);
    }
}
