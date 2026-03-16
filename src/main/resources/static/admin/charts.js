function parseChartData(canvas) {
    try {
        return JSON.parse(canvas.dataset.chart || "{}");
    } catch (e) {
        return {};
    }
}

function drawBarChart(canvas, data, title) {
    const ctx = canvas.getContext("2d");
    const entries = Object.entries(data);
    const width = canvas.width = canvas.clientWidth * window.devicePixelRatio;
    const height = canvas.height = 280 * window.devicePixelRatio;
    ctx.scale(window.devicePixelRatio, window.devicePixelRatio);
    ctx.clearRect(0, 0, width, height);
    ctx.fillStyle = "#1f2937";
    ctx.font = "600 16px IBM Plex Sans";
    ctx.fillText(title, 20, 24);
    if (!entries.length) {
        ctx.fillStyle = "#6b7280";
        ctx.fillText("No data", 20, 60);
        return;
    }
    const max = Math.max(...entries.map(([, value]) => value), 1);
    entries.slice(0, 8).forEach((entry, index) => {
        const [label, value] = entry;
        const y = 48 + index * 28;
        const barWidth = (value / max) * 320;
        ctx.fillStyle = "#d7e9e7";
        ctx.fillRect(160, y - 12, 320, 14);
        ctx.fillStyle = "#0f766e";
        ctx.fillRect(160, y - 12, barWidth, 14);
        ctx.fillStyle = "#374151";
        ctx.font = "12px IBM Plex Sans";
        ctx.fillText(label, 20, y);
        ctx.fillText(String(value), 490, y);
    });
}

function drawDonutChart(canvas, data, title) {
    const ctx = canvas.getContext("2d");
    const entries = Object.entries(data);
    const width = canvas.width = canvas.clientWidth * window.devicePixelRatio;
    const height = canvas.height = 280 * window.devicePixelRatio;
    ctx.scale(window.devicePixelRatio, window.devicePixelRatio);
    ctx.clearRect(0, 0, width, height);
    ctx.fillStyle = "#1f2937";
    ctx.font = "600 16px IBM Plex Sans";
    ctx.fillText(title, 20, 24);
    if (!entries.length) {
        ctx.fillStyle = "#6b7280";
        ctx.fillText("No data", 20, 60);
        return;
    }
    const colors = ["#0f766e", "#d97706", "#2563eb", "#dc2626", "#7c3aed", "#0891b2", "#059669", "#9333ea"];
    const total = entries.reduce((acc, [, value]) => acc + value, 0);
    let start = -Math.PI / 2;
    entries.slice(0, 6).forEach((entry, index) => {
        const [label, value] = entry;
        const angle = (value / total) * Math.PI * 2;
        ctx.beginPath();
        ctx.strokeStyle = colors[index % colors.length];
        ctx.lineWidth = 28;
        ctx.arc(150, 150, 70, start, start + angle);
        ctx.stroke();
        start += angle;
        ctx.fillStyle = "#374151";
        ctx.font = "12px IBM Plex Sans";
        ctx.fillText(label + " " + value, 260, 80 + index * 24);
    });
}

function drawCharts() {
    document.querySelectorAll(".chart-canvas").forEach(canvas => {
        const data = parseChartData(canvas);
        const title = canvas.dataset.title || "";
        if ((canvas.dataset.chartType || "bar") === "donut") {
            drawDonutChart(canvas, data, title);
        } else {
            drawBarChart(canvas, data, title);
        }
    });
}

window.addEventListener("load", drawCharts);
window.addEventListener("resize", drawCharts);
