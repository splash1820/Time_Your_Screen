// script.js
let appUsageChart
let weeklyChart
let productivityChart
let heatmapChart
let currentDate = new Date().toISOString().split("T")[0]

document.addEventListener("DOMContentLoaded", () => {
    const theme = localStorage.getItem("theme") || "dark"
    document.documentElement.setAttribute("data-theme", theme)
    updateThemeButton(theme)

    document.getElementById("dateSelector").value = currentDate

    const prevBtn = document.getElementById("prevDay")
    const nextBtn = document.getElementById("nextDay")

    if (prevBtn) prevBtn.addEventListener("click", () => shiftDateBy(-1))
    if (nextBtn) nextBtn.addEventListener("click", () => shiftDateBy(1))
    const dateInput = document.getElementById("dateSelector")
    dateInput.addEventListener("change", () => {
        currentDate = dateInput.value
        updateNavButtonsState()
        loadAllData()
    })

    updateNavButtonsState()
    loadAllData()

    // Refresh data every 30 seconds if viewing today
    setInterval(() => {
        if (currentDate === new Date().toISOString().split("T")[0]) {
            loadAllData()
        }
    }, 30000)
})

function loadAllData() {
    loadSummaryForDate(currentDate)
    loadActivityForDate(currentDate)
    loadProductivityForDate(currentDate)
    loadGoalsForDate(currentDate)
    loadWeeklyStats()
    loadHeatmap(currentDate)
    loadCategoryManagement()
}

function loadTodayData() {
    currentDate = new Date().toISOString().split("T")[0]
    document.getElementById("dateSelector").value = currentDate
    loadAllData()
}

function loadDateData() {
    currentDate = document.getElementById("dateSelector").value
    loadAllData()
}

function loadSummaryForDate(date) {
    fetch(`/api/screentime/summary/date/${date}`)
        .then((response) => response.json())
        .then((data) => {
            const totalSeconds = data.totalScreenTimeSeconds || 0
            const hours = Math.floor(totalSeconds / 3600)
            const minutes = Math.floor((totalSeconds % 3600) / 60)
            document.getElementById("totalTime").textContent = `${hours}h ${minutes}m`

            updateAppUsageChart(data.appUsage)
        })
        .catch((error) => console.error("Error loading summary:", error))
}

function loadActivityForDate(date) {
    fetch(`/api/screentime/date/${date}/aggregated`)
        .then((response) => response.json())
        .then((data) => {
            const container = document.getElementById("recentActivity")
            container.innerHTML = ""

            if (data.length === 0) {
                container.innerHTML = '<p style="text-align: center; color: #999;">No activity recorded yet today</p>'
                return
            }

            data.forEach((session) => {
                const item = document.createElement("div")
                item.className = "activity-item"

                const durationSeconds = session.durationSeconds || 0
                const hours = Math.floor(durationSeconds / 3600)
                const minutes = Math.floor((durationSeconds % 3600) / 60)

                let timeDisplay = ""
                if (hours > 0) {
                    timeDisplay = `${hours}h ${minutes}m`
                } else {
                    timeDisplay = `${minutes}m`
                }

                item.innerHTML = `
                    <div>
                        <div class="app-name">${session.applicationName || "Unknown"}</div>
                    </div>
                    <div class="duration">${timeDisplay}</div>
                `

                if (isBrowser(session.applicationName)) {
                    item.addEventListener("click", () => {
                        showWebsiteBreakdown(session.applicationName)
                    })
                    item.style.backgroundColor = "rgba(0,123,255,0.05)"
                }

                container.appendChild(item)
            })
        })
        .catch((error) => {
            console.error("Error loading activity:", error)
            document.getElementById("recentActivity").innerHTML =
                '<p style="text-align: center; color: red;">Error loading activity</p>'
        })
}

function formatDateYYYYMMDD(dateObj) {
    const y = dateObj.getFullYear()
    const m = String(dateObj.getMonth() + 1).padStart(2, "0")
    const d = String(dateObj.getDate()).padStart(2, "0")
    return `${y}-${m}-${d}`
}

function shiftDateBy(days) {
    const parts = currentDate.split("-").map(Number)
    const dt = new Date(parts[0], parts[1] - 1, parts[2])
    dt.setDate(dt.getDate() + days)
    currentDate = formatDateYYYYMMDD(dt)
    document.getElementById("dateSelector").value = currentDate
    updateNavButtonsState()
    loadAllData()
}

function updateNavButtonsState() {
    const nextBtn = document.getElementById("nextDay")
    if (!nextBtn) return
    const todayStr = new Date().toISOString().split("T")[0]
    nextBtn.disabled = currentDate >= todayStr
}

function updateAppUsageChart(appUsage) {
    const ctx = document.getElementById("appUsageChart").getContext("2d")
    if (appUsageChart) appUsageChart.destroy()

    if (!appUsage || appUsage.length === 0) {
        ctx.font = "16px Arial"
        ctx.fillStyle = "#999"
        ctx.textAlign = "center"
        ctx.fillText("No data available", ctx.canvas.width / 2, ctx.canvas.height / 2)
        return
    }

    const labels = appUsage.slice(0, 8).map((item) => item.appName)
    const data = appUsage.slice(0, 8).map((item) => Math.floor(item.duration / 60))

    // generate 8 tones of accent with varying alpha
    const colors = data.map((_, i) => `rgba(0, 209, 255, ${0.25 + (i / (data.length + 2)) * 0.55})`)

    appUsageChart = new Chart(ctx, {
        type: "doughnut",
        data: {
            labels,
            datasets: [
                {
                    data,
                    backgroundColor: [
                        "#FF6B6B", // Vibrant Red
                        "#4ECDC4", // Teal
                        "#FFE66D", // Bright Yellow
                        "#95E1D3", // Mint Green
                        "#C7CEEA", // Lavender
                        "#FF8B94", // Coral
                        "#A8D8EA", // Sky Blue
                        "#AA96DA", // Purple
                    ],
                    borderColor: "rgba(0, 209, 255, 0.6)",
                    borderWidth: 1,
                },
            ],
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            onClick: (event, elements) => {
                if (elements.length > 0) {
                    const index = elements[0].index
                    const appName = labels[index]
                    if (appName && isBrowser(appName)) {
                        showWebsiteBreakdown(appName)
                    }
                }
            },
            plugins: {
                legend: {
                    position: "bottom",
                    labels: { color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0" },
                },
                tooltip: {
                    callbacks: {
                        label: (context) => context.label + ": " + context.parsed + " minutes",
                    },
                },
            },
        },
    })
}

function loadWeeklyStats() {
    fetch("/api/screentime/summary/weekly")
        .then((response) => response.json())
        .then((data) => {
            updateWeeklyChart(data.weeklyData)
        })
        .catch((error) => console.error("Error loading weekly stats:", error))
}

function updateWeeklyChart(weeklyData) {
    const ctx = document.getElementById("weeklyChart").getContext("2d")

    if (weeklyChart) {
        weeklyChart.destroy()
    }

    if (!weeklyData || weeklyData.length === 0) {
        ctx.font = "16px Arial"
        ctx.fillStyle = "#999"
        ctx.textAlign = "center"
        ctx.fillText("No weekly data available", ctx.canvas.width / 2, ctx.canvas.height / 2)
        return
    }

    const labels = weeklyData.map((day) => {
        const date = new Date(day.date)
        return date.toLocaleDateString("en-US", { weekday: "short", month: "short", day: "numeric" })
    })

    const data = weeklyData.map((day) => {
        const seconds = day.totalScreenTimeSeconds || 0
        return Number.parseFloat((seconds / 3600).toFixed(2)) // Convert to hours with 2 decimals
    })

    weeklyChart = new Chart(ctx, {
        type: "line",
        data: {
            labels: labels,
            datasets: [
                {
                    label: "Screen Time (hours)",
                    data: data,
                    borderColor: "#007bff",
                    backgroundColor: "rgba(0, 123, 255, 0.1)",
                    tension: 0.4,
                    fill: true,
                },
            ],
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: "Hours",
                    },
                },
            },
            plugins: {
                tooltip: {
                    callbacks: {
                        label: (context) => "Screen Time: " + context.parsed.y.toFixed(2) + " hours",
                    },
                },
            },
        },
    })
}

function loadProductivityForDate(date) {
    fetch(`api/screentime/summary/productivity/${date}`)
        .then((response) => response.json())
        .then((data) => {
            document.getElementById("productivityScore").textContent = data.productivityScore + "%"
            updateProductivityChart(data)
        })
        .catch((error) => console.error("Error loading productivity stats:", error))
}

function updateProductivityChart(data) {
    const ctx = document.getElementById("productivityChart").getContext("2d")
    if (productivityChart) productivityChart.destroy()

    const productive = Math.floor(data.productive / 60)
    const neutral = Math.floor(data.neutral / 60)
    const entertainment = Math.floor(data.entertainment / 60)

    productivityChart = new Chart(ctx, {
        type: "bar",
        data: {
            labels: ["Productive", "Neutral", "Entertainment"],
            datasets: [
                {
                    label: "Time (minutes)",
                    data: [productive, neutral, entertainment],
                    backgroundColor: ["#00d1ff", "rgba(0, 209, 255, 0.45)", "#8ea1c0"],
                    borderColor: ["rgba(0, 209, 255, 0.8)", "rgba(0, 209, 255, 0.6)", "#8ea1c0"],
                    borderWidth: 1,
                },
            ],
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                x: {
                    ticks: { color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0" },
                },
                y: {
                    beginAtZero: true,
                    ticks: { color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0" },
                },
            },
        },
    })
}

function loadGoalsForDate(date) {
    fetch(`/api/screentime/goals/status/${date}`)
        .then((response) => response.json())
        .then((data) => {
            const totalPercent = Math.min(Math.max(data.totalPercentage || 0, 0), 100)
            document.getElementById("totalProgress").style.width = totalPercent + "%"
            document.getElementById("totalGoalText").textContent =
                formatHours(data.totalUsed) + " / " + formatHours(data.totalLimit)

            const entPercentRaw = (data.entertainmentUsed * 100) / (data.entertainmentLimit || 1)
            const entPercent = Math.min(Math.max(Math.floor(entPercentRaw), 0), 100)
            document.getElementById("entertainmentProgress").style.width = entPercent + "%"
            document.getElementById("entertainmentGoalText").textContent =
                formatHours(data.entertainmentUsed) + " / " + formatHours(data.entertainmentLimit)

            const prodPercent = Math.min(Math.max(data.productivePercentage || 0, 0), 100)
            document.getElementById("productiveProgress").style.width = prodPercent + "%"
            document.getElementById("productiveGoalText").textContent =
                formatHours(data.productiveAchieved) + " / " + formatHours(data.productiveGoal)

            if (totalPercent >= 90) {
                document.getElementById("totalProgress").style.backgroundColor = "#8ea1c0"
            }
        })
        .catch((error) => console.error("Error loading goals:", error))
}

function formatHours(seconds) {
    const hours = Math.floor(seconds / 3600)
    const minutes = Math.floor((seconds % 3600) / 60)
    return hours + "h " + minutes + "m"
}

function exportData() {
    const startDate = prompt(
        "Start date (YYYY-MM-DD):",
        new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString().split("T")[0],
    )
    const endDate = prompt("End Date (YYYY-MM-DD):", new Date().toISOString().split("T")[0])

    if (startDate && endDate) {
        window.location.href = `/api/screentime/export/csv?startDate=${startDate}&endDate=${endDate}`
    }
}

function loadHeatmap(date) {
    fetch(`/api/screentime/heatmap/${date}`)
        .then((response) => response.json())
        .then((data) => {
            console.log("hourly usage:",data.hourlyUsage)
            updateHeatmapChart(data.hourlyUsage)
        })
        .catch((err) => console.error("Error loading heatmap:", err))
}

function updateHeatmapChart(hourlyUsage) {
    const ctx = document.getElementById("heatmapChart").getContext("2d")
    if (heatmapChart) heatmapChart.destroy()

    const hours = Array.from({ length: 24 }, (_, i) => `${i}:00`)
    const data = Array.from({ length: 24 }, (_, i) => hourlyUsage[i] || 0)
    const maxValue = Math.max(...data, 0)
    const colors = data.map((value) => {
        const intensity = maxValue > 0 ? value / maxValue : 0
        return `rgba(0, 209, 255, ${0.2 + intensity * 0.8})`
    })

    heatmapChart = new Chart(ctx, {
        type: "bar",
        data: {
            labels: hours,
            datasets: [
                {
                    label: "Usage (minutes)",
                    data,
                    backgroundColor: colors,
                    borderColor: "rgba(0, 209, 255, 0.6)",
                    borderWidth: 1,
                },
            ],
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: "Minutes",
                        color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0",
                    },
                    ticks: { color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0" },
                },
                x: {
                    title: {
                        display: true,
                        text: "Hour of Day",
                        color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0",
                    },
                    ticks: { color: getComputedStyle(document.documentElement).getPropertyValue("--muted").trim() || "#8ea1c0" },
                },
            },
        },
    })
}

function toggleTheme() {
    const current = document.documentElement.getAttribute("data-theme")
    const next = current === "dark" ? "light" : "dark"

    document.documentElement.setAttribute("data-theme", next)
    localStorage.setItem("theme", next)
    updateThemeButton(next)
}

function updateThemeButton(theme) {
    const btn = document.getElementById("themeToggle")
    btn.textContent = theme === "dark" ? "☀️ Light Mode" : "🌙 Dark Mode"
}

function isBrowser(appName) {
    if (!appName) return false
    const browsers = ["chrome", "firefox", "edge", "brave", "opera", "safari"]
    return browsers.some((browser) => String(appName).toLowerCase().includes(browser))
}

function showWebsiteBreakdown(appName) {
    fetch(`/api/screentime/app/${encodeURIComponent(appName)}/websites?date=${currentDate}`)
        .then((response) => response.json())
        .then((websites) => {
            const modal = document.getElementById("websiteModal")
            const title = document.getElementById("modalTitle")
            const list = document.getElementById("ListOfWebsites")

            if (appName != null) console.log(appName)
            else console.log("appName is null")
            title.textContent = `${appName} - Website Breakdown`
            list.innerHTML = ""

            if (websites.length === 0) {
                list.innerHTML = '<p style = "text-align:center;color:#999;">No Website data available</p>'
            } else {
                websites.forEach((site) => {
                    const div = document.createElement("div")
                    div.className = "website-item"

                    const minutes = Math.floor(site.durationSeconds / 60)
                    const hours = Math.floor(minutes / 60)
                    const mins = minutes % 60
                    const timeDisplay = hours > 0 ? `${hours}h ${mins}m` : `${mins}m`

                    div.innerHTML = `
                        <div class="website-name">${site.website || "Unknown"}</div>
                        <div class="duration">${timeDisplay}</div>`
                    list.appendChild(div)
                })
            }
            modal.style.display = "block"
        })
        .catch((error) => console.error("Error loading websites:", error))
}

function closeModal() {
    document.getElementById("websiteModal").style.display = "none"
}

function openGoalsEditor() {
    fetch('/api/screentime/goals')
        .then(response => response.json())
        .then(goals => {
            document.getElementById('totalLimitInput').value = goals.totalLimitSeconds / 3600;
            document.getElementById('entertainmentLimitInput').value = goals.entertainmentLimitSeconds / 3600;
            document.getElementById('productiveGoalInput').value = goals.productiveGoalSeconds / 3600;

            document.getElementById('goalsModal').style.display = 'block';
        })
        .catch(error => console.error('Error loading goals:', error));
}

function closeGoalsEditor() {
    document.getElementById('goalsModal').style.display = 'none';
}

function saveGoals() {
    const totalLimit = parseFloat(document.getElementById('totalLimitInput').value) * 3600;
    const entertainmentLimit = parseFloat(document.getElementById('entertainmentLimitInput').value) * 3600;
    const productiveGoal = parseFloat(document.getElementById('productiveGoalInput').value) * 3600;

    fetch('/api/screentime/goals', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify({
            totalLimitSeconds: totalLimit,
            entertainmentLimitSeconds: entertainmentLimit,
            productiveGoalSeconds: productiveGoal
        })
    })
        .then(response => response.json())
        .then(() => {
            closeGoalsEditor();
            loadGoalsForDate(currentDate)
            alert('Goals updated successfully!');
        })
        .catch(error => {
            console.error('Error saving goals:', error);
            alert('Error saving goals');
        });
}

function showTab(tabName) {
    document.querySelectorAll('.tab-btn').forEach(btn => btn.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(content => content.classList.remove('active'));

    event.target.classList.add('active');
    document.getElementById(tabName + 'Tab').classList.add('active');
}

function loadCategoryManagement() {
    fetch('/api/screentime/category/options')
        .then(response => response.json())
        .then(data => {
            renderGroupedList('app', data.apps, 'APP');
            renderGroupedList('website', data.websitesByBrowser, 'WEBSITE');
            renderGroupedList('windowTitle', data.windowsByApp, 'WINDOW_TITLE');
        });

    loadRules();
}

function renderGroupedList(type, groupedItems, ruleType) {
    const container = document.getElementById(type + 'List');
    container.innerHTML = '';

    if (Object.keys(groupedItems).length === 0) {
        container.innerHTML = '<p style="text-align: center; color: #999;">No items available</p>';
        return;
    }

    Object.entries(groupedItems).forEach(([parent, items]) => {
        const groupDiv = document.createElement('div');
        groupDiv.className = 'category-group';

        const headerDiv = document.createElement('div');
        headerDiv.className = 'category-group-header';
        headerDiv.innerHTML = `
            <span class="expand-arrow" onclick="toggleGroup(this)">▼</span>
            <strong>${parent}</strong>
            <span style="color: #999; margin-left: 10px;">(${items.length} items)</span>
        `;

        const contentDiv = document.createElement('div');
        contentDiv.className = 'category-group-content';

        Object.entries(groupedItems).forEach(item => {
            const itemDiv = document.createElement('div');
            itemDiv.className = 'category-item';

            const text = item.text;
            const category = item.category || 'NEUTRAL';
            const inherited = item.inherited || false;
            const inheritedFrom = item.inheritedFrom || '';

            itemDiv.innerHTML = `
                <div style="padding-left: 20px;">
                    ${text}
                    ${inherited ? `<span style="margin-left: 5px; color: #999;">↑ (from ${inheritedFrom})</span>` : ''}
                    ${category !== 'NEUTRAL' ? `<span style="margin-left: 10px; font-weight: bold; color: ${getCategoryColor(category)}">[${category}]</span>` : ''}
                </div>
                <div class="category-buttons">
                    ${createCategoryButtons(ruleType, text, category, inherited)}
                </div>
            `;

            contentDiv.appendChild(itemDiv);
        });

        groupDiv.appendChild(headerDiv);
        groupDiv.appendChild(contentDiv);
        container.appendChild(groupDiv);
    });
}

function toggleGroup(arrow) {
    const header = arrow.parentElement;
    const content = header.nextElementSibling;

    if (content.style.display === 'none') {
        content.style.display = 'block';
        arrow.textContent = '▼';
    } else {
        content.style.display = 'none';
        arrow.textContent = '▶';
    }
}

function createCategoryButtons(ruleType, pattern, currentCategory, inherited) {
    return `
        <button class="category-btn ${currentCategory === 'PRODUCTIVE' && !inherited ? 'productive' : ''}" 
                style="${currentCategory === 'PRODUCTIVE' && inherited ? 'border-color: #28a745; color: #28a745;' : ''}"
                onclick="setCategory('${ruleType}', \`${pattern}\`, 'PRODUCTIVE')">
            ${currentCategory === 'PRODUCTIVE' && inherited ? '↑ ' : ''}Productive
        </button>
        <button class="category-btn ${currentCategory === 'NEUTRAL' && !inherited ? 'neutral' : ''}" 
                style="${currentCategory === 'NEUTRAL' && inherited ? 'border-color: #ffc107; color: #ffc107;' : ''}"
                onclick="setCategory('${ruleType}', \`${pattern}\`, 'NEUTRAL')">
            ${currentCategory === 'NEUTRAL' && inherited ? '↑ ' : ''}Neutral
        </button>
        <button class="category-btn ${currentCategory === 'ENTERTAINMENT' && !inherited ? 'entertainment' : ''}" 
                style="${currentCategory === 'ENTERTAINMENT' && inherited ? 'border-color: #dc3545; color: #dc3545;' : ''}"
                onclick="setCategory('${ruleType}', \`${pattern}\`, 'ENTERTAINMENT')">
            ${currentCategory === 'ENTERTAINMENT' && inherited ? '↑ ' : ''}Entertainment
        </button>
    `;
}

function getCategoryColor(category) {
    switch(category) {
        case 'PRODUCTIVE': return '#28a745';
        case 'ENTERTAINMENT': return '#dc3545';
        case 'NEUTRAL': return '#ffc107';
        default: return '#999';
    }
}
function setCategory(ruleType, pattern, category) {
    fetch('/api/screentime/category/rule', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ ruleType, pattern, category })
    })
        .then(() => {
            loadRules();
            loadCategoryManagement(); // Refresh to show current category
            loadAllData(); // Refresh all stats
        })
        .catch(error => console.error('Error saving rule:', error));
}

function loadRules() {
    fetch('/api/screentime/category/rules')
        .then(response => response.json())
        .then(rules => {
            const container = document.getElementById('rulesList');
            container.innerHTML = '';

            if (rules.length === 0) {
                container.innerHTML = '<p style="text-align: center; color: #999;">No rules defined yet</p>';
                return;
            }

            rules.forEach(rule => {
                const div = document.createElement('div');
                div.className = 'rule-item';

                const categoryClass = rule.category.toLowerCase();

                div.innerHTML = `
                    <div>
                        <strong>${rule.ruleType.replace('_', ' ')}</strong>: ${rule.pattern}
                        <span class="category-${categoryClass}" style="margin-left: 10px; font-weight: bold;">
                            ${rule.category}
                        </span>
                    </div>
                    <button class="delete-btn" onclick="deleteRule(${rule.id})">Delete</button>
                `;

                container.appendChild(div);
            });
        })
        .catch(error => console.error('Error loading rules:', error));
}

function deleteRule(id) {
    if (!confirm('Delete this rule?')) return;

    fetch(`/api/screentime/category/rule/${id}`, { method: 'DELETE' })
        .then(() => {
            loadRules();
            loadAllData();
        })
        .catch(error => console.error('Error deleting rule:', error));
}

function escapeHtml(text) {
    return text.replace(/'/g, "\\'");
}

//close modal when clicking outside
window.onclick = (event) => {
    const modal = document.getElementById("websiteModal")
    const goalsModal = document.getElementById('goalsModal');
    if (event.target == modal) {
        modal.style.display = "none"
    }
    if (event.target == goalsModal) {
        goalsModal.style.display = 'none';
    }
}
