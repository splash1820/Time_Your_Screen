// script.js
let appUsageChart;
let weeklyChart;
let productivityChart;
let heatmapChart;
let currentDate = new Date().toISOString().split('T')[0];

document.addEventListener('DOMContentLoaded', function() {
    const theme = localStorage.getItem('theme') || 'light';
    document.documentElement.setAttribute('data-theme',theme)
    updateThemeButton(theme);
    document.getElementById('dateSelector').value = currentDate;
    loadAllData();
    // Refresh data every 30 seconds
    setInterval(() => {
        if(currentDate === new Date().toISOString().split('T')[0]){
            loadAllData();
        }
    }, 30000);
});

function loadAllData(){
    loadSummaryForDate(currentDate);
    loadActivityForDate(currentDate);
    loadProductivityForDate(currentDate);
    loadGoalsForDate(currentDate);
    loadWeeklyStats();
    loadHeatmap();
}

function loadTodayData(){
    currentDate = new Date().toISOString().split('T')[0];
    document.getElementById('dateSelector').value = currentDate;
    loadAllData();
}

function loadDateData(){
    currentDate = document.getElementById('dateSelector').value;
    loadAllData();
}

function loadSummaryForDate(date) {
    fetch(`/api/screentime/summary/date/${date}`)
        .then(response => response.json())
        .then(data => {
            const totalSeconds = data.totalScreenTimeSeconds || 0;
            const hours = Math.floor(totalSeconds / 3600);
            const minutes = Math.floor((totalSeconds % 3600) / 60);
            document.getElementById('totalTime').textContent = `${hours}h ${minutes}m`;

            updateAppUsageChart(data.appUsage);
        })
        .catch(error => console.error('Error loading summary:', error));
}

function loadActivityForDate(date) {
    fetch(`/api/screentime/date/${date}/aggregated`)
        .then(response => response.json())
        .then(data => {
            const container = document.getElementById('recentActivity');
            container.innerHTML = '';

            if (data.length === 0) {
                container.innerHTML = '<p style="text-align: center; color: #999;">No activity recorded yet today</p>';
                return;
            }

            data.forEach(session => {
                const item = document.createElement('div');
                item.className = 'activity-item';

                const durationSeconds = session.durationSeconds || 0;
                const hours = Math.floor(durationSeconds / 3600);
                const minutes = Math.floor((durationSeconds % 3600) / 60);

                let timeDisplay = '';
                if (hours > 0) {
                    timeDisplay = `${hours}h ${minutes}m`;
                } else {
                    timeDisplay = `${minutes}m`;
                }

                item.innerHTML = `
                    <div>
                        <div class="app-name">${session.applicationName || 'Unknown'}</div>
                    </div>
                    <div class="duration">${timeDisplay}</div>
                `;
                console.log(session.applicationName)
                if(isBrowser(session.applicationName)){
                    item.addEventListener('click',() =>{
                        showWebsiteBreakdown(session.applicationName);
                    });
                    item.style.backgroundColor ='rgba(0,123,255,0.05)';
                }

                container.appendChild(item);
            });
        })
        .catch(error => {
            console.error('Error loading activity:', error);
            document.getElementById('recentActivity').innerHTML =
                '<p style="text-align: center; color: red;">Error loading activity</p>';
        });
}

function updateAppUsageChart(appUsage) {
    const ctx = document.getElementById('appUsageChart').getContext('2d');

    if (appUsageChart) {
        appUsageChart.destroy();
    }

    if (!appUsage || appUsage.length === 0) {
        ctx.font = '16px Arial';
        ctx.fillStyle = '#999';
        ctx.textAlign = 'center';
        ctx.fillText('No data available', ctx.canvas.width / 2, ctx.canvas.height / 2);
        return;
    }

    const labels = appUsage.slice(0, 8).map(item => item.appName);
    const data = appUsage.slice(0, 8).map(item => Math.floor(item.duration / 60)); // Convert to minutes

    appUsageChart = new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: [
                    '#FF6384', '#36A2EB', '#FFCE56', '#4BC0C0',
                    '#9966FF', '#FF9F40', '#FF6384', '#C9CBCF'
                ]
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            onClick: (event,elements) =>{
                if(elements.length>0){
                    const index = elements[0].index;
                    const appName = labels[index];
                    if(appName!=null) console.log(appName);
                    else console.log('app name is null')
                    if(isBrowser(appName)){
                        showWebsiteBreakdown(appName);
                    }
                }
            },
            plugins: {
                legend: {
                    position: 'bottom'
                },
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return context.label + ': ' + context.parsed + ' minutes';
                        }
                    }
                }
            }
        }
    });
}

function loadWeeklyStats() {
    fetch('/api/screentime/summary/weekly')
        .then(response => response.json())
        .then(data => {
            updateWeeklyChart(data.weeklyData);
        })
        .catch(error => console.error('Error loading weekly stats:', error));
}

function updateWeeklyChart(weeklyData) {
    const ctx = document.getElementById('weeklyChart').getContext('2d');

    if (weeklyChart) {
        weeklyChart.destroy();
    }

    if (!weeklyData || weeklyData.length === 0) {
        ctx.font = '16px Arial';
        ctx.fillStyle = '#999';
        ctx.textAlign = 'center';
        ctx.fillText('No weekly data available', ctx.canvas.width / 2, ctx.canvas.height / 2);
        return;
    }

    const labels = weeklyData.map(day => {
        const date = new Date(day.date);
        return date.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' });
    });

    const data = weeklyData.map(day => {
        const seconds = day.totalScreenTimeSeconds || 0;
        return parseFloat((seconds / 3600).toFixed(2)); // Convert to hours with 2 decimals
    });

    weeklyChart = new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [{
                label: 'Screen Time (hours)',
                data: data,
                borderColor: '#007bff',
                backgroundColor: 'rgba(0, 123, 255, 0.1)',
                tension: 0.4,
                fill: true
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: true,
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: 'Hours'
                    }
                }
            },
            plugins: {
                tooltip: {
                    callbacks: {
                        label: function(context) {
                            return 'Screen Time: ' + context.parsed.y.toFixed(2) + ' hours';
                        }
                    }
                }
            }
        }
    });
}

function loadProductivityForDate(date){
    fetch(`api/screentime/summary/productivity/${date}`)
        .then(response => response.json())
        .then(data => {
            document.getElementById('productivityScore').textContent = data.productivityScore + '%';
            updateProductivityChart(data);
        })
        .catch(error => console.error('Error loading productivity stats:',error));
}

function updateProductivityChart(data){
    console.log('data received: '+data);
    const ctx = document.getElementById('productivityChart').getContext('2d');

    if(productivityChart){
        productivityChart.destroy();
    }

    const productive = Math.floor(data.productive / 60);
    const neutral = Math.floor(data.neutral / 60);
    const entertainment = Math.floor(data.entertainment/60);

    productivityChart = new Chart(ctx,{
        type:'bar',
        data:{
            labels: ['Productive','Neutral','Entertainment'],
            datasets: [{
                label: 'Time (minutes)',
                data: [productive,neutral,entertainment],
                backgroundColor: ['#28a745','#ffc107','#dc3545']
            }]
        },
        options:{
            responsive: true,
            scales:{
                y:{
                    beginAtZero:true
                }
            }
        }
    })
}

function loadGoalsForDate(date){
    fetch(`/api/screentime/goals/status/${date}`)
        .then (response =>response.json())
        .then(data => {
            //Total
            const totalPercent = Math.min(data.totalPercentage,100);
            document.getElementById('totalProgress').style.width = totalPercent+"%";
            document.getElementById('totalGoalText').textContent=formatHours(data.totalUsed)+' / '+formatHours(data.totalLimit);

            //Entertainment
            const entPercent = Math.floor((data.entertainmentUsed*100)/data.entertainmentLimit,100);
            document.getElementById('entertainmentProgress').style.width= entPercent+"%";
            document.getElementById('entertainmentGoalText').textContent=formatHours(data.entertainmentUsed)+' / '+formatHours(data.entertainmentLimit);

            //Productive
            const prodPercent = Math.min(data.productivePercentage,100);
            document.getElementById('productiveProgress').style.width = prodPercent+"%";
            document.getElementById('productiveGoalText').textContent = formatHours(data.productiveAchieved)+' / '+formatHours(data.productiveGoal);

            //Warning if exceeded
            if(data.totalPercentage >=90){
                document.getElementById('totalProgress').style.backgroundColor = '#dc3545';
            }
        })
        .catch(error => console.error('Error loading goals:',error));
}

function formatHours(seconds){
    const hours = Math.floor(seconds/3600);
    const minutes = Math.floor((seconds%3600)/60);
    return hours +'h '+minutes+'m';
}

function exportData(){
    const startDate = prompt("Start date (YYYY-MM-DD):",new Date(Date.now() - 30*24*60*60*1000).toISOString().split('T')[0]);
    const endDate = prompt("End Date (YYYY-MM-DD):",new Date().toString().split('T')[0]);

    if(startDate && endDate){
        window.location.href = `/api/screentime/export/csv?startDate=${startDate}&endDAte=${endDate}`;
    }
}

function loadHeatmap(){
    fetch('/api/screentime/heatmap')
        .then(response => response.json())
        .then(data => {
            updateHeatmapChart(data.hourlyUsage);
        })
        .catch(err =>console.error('Error loading heatmap:', error));
}

function updateHeatmapChart(hourlyUsage){
    const ctx = document.getElementById('heatmapChart').getContext('2d');

    if(heatmapChart){
        heatmapChart.destroy();
    }

    const hours = Array.from({length:24},(_,i)=> i = `${i}:00`);
    const data = Array.from({length:24},(_,i)=>hourlyUsage[i] || 0);

    const maxValue = Math.max(...data);
    const colors = data.map(value =>{
        const intensity = maxValue > 0 ? value / maxValue : 0;
        return `rgba(0, 123, 255, ${0.2 + intensity * 0.8})`;
    });

    heatmapChart = new Chart(ctx,{
        type :'bar',
        data: {
            labels: hours,
            datasets:[{
                label:'Usage (minutes)',
                data: data,
                backgroundColor:colors,
                borderColor: "#007bff",
                borderWidth:1
            }]
        },
        options:{
            responsive: true,
            maintainAspectRation:true,
            scales:{
                y:{
                    beginAtZero:true,
                    title:{
                        display:true,
                        text:'Minutes'
                    }
                },
                x:{
                    title:{
                        display:true,
                        text:'Hour of Day'
                    }
                }
            }
        }
    })
}

function toggleTheme(){
    const current = document.documentElement.getAttribute('data-theme');
    const next = current === 'dark' ? 'light' :'dark';

    document.documentElement.setAttribute('data-theme',next);
    localStorage.setItem('theme',next);
    updateThemeButton(next);
}

function updateThemeButton(theme){
    const btn = document.getElementById('themeToggle');
    btn.textContent = theme ==='dark' ? '☀️ Light Mode' : '🌙 Dark Mode';
}

function isBrowser(appName){
    const browsers = ['chrome','firefox','edge','brave','opera','safari'];
    return browsers.some(browser => appName.toLowerCase().includes(browser));
}

function showWebsiteBreakdown(appName){
    fetch(`/api/screentime/app/${encodeURIComponent(appName)}/websites?date=${currentDate}`)
        .then(response => response.json())
        .then(websites => {
            const modal = document.getElementById('websiteModal');
            const title = document.getElementById('modalTitle');
            const list = document.getElementById('websiteList');

            if(appName!=null)console.log(appName);
            else console.log('appName is null')
            title.textContent = `${appName} - Website Breakdown`;
            list.innerHTML = '';

            if(websites.length ===0){
                list.innerHTML = '<p style = "text-align:center;color:#999;">No Website data available</p>';
            }
            else{
                websites.forEach(site => {
                    const div = document.createElement('div');
                    div.className ='website-item';

                    const minutes = Math.floor(site.durationSeconds / 60);
                    const hours = Math.floor(minutes / 60);
                    const mins = minutes % 60;
                    const timeDisplay = hours > 0 ? `${hours}h ${mins}m` : `${mins}m`;

                    div.innerHTML = `
                        <div class="website-name">${site.website || 'Unknown'}</div>
                        <div class="duration">${timeDisplay}</div>`;
                    list.appendChild(div);
                });
            }
            modal.style.display ='block';
        })
        .catch(error => console.error('Error loading websites:',error));
}

function closeModal(){
    document.getElementById('websiteModal').style.display ='none';
}

//close modal when clicking outside
window.onclick = function(event){
    const modal = document.getElementById('websiteModal');
    if(event.target == modal){
        modal.style.display = 'none';
    }
}