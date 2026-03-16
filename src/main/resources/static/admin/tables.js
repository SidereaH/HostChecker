function normalizeSortValue(value) {
    if (value == null) {
        return "";
    }
    return String(value).trim();
}

function parseSortableValue(cell) {
    const raw = normalizeSortValue(cell.dataset.sortValue || cell.textContent);
    if (raw === "") {
        return { type: "text", value: "" };
    }
    if (/^-?\d+(\.\d+)?$/.test(raw)) {
        return { type: "number", value: Number(raw) };
    }
    return { type: "text", value: raw.toLowerCase() };
}

function compareValues(left, right) {
    if (left.type === "number" && right.type === "number") {
        return left.value - right.value;
    }
    return String(left.value).localeCompare(String(right.value), undefined, { numeric: true, sensitivity: "base" });
}

function updateHeaderState(headers, activeIndex, direction) {
    headers.forEach((header, index) => {
        header.dataset.sortDirection = index === activeIndex ? direction : "";
    });
}

function attachSortableTable(table) {
    const headers = Array.from(table.querySelectorAll("thead th"));
    const body = table.tBodies[0];
    if (!headers.length || !body) {
        return;
    }
    headers.forEach((header, index) => {
        header.classList.add("sortable-header");
        header.addEventListener("click", () => {
            const rows = Array.from(body.rows);
            const nextDirection = header.dataset.sortDirection === "asc" ? "desc" : "asc";
            rows.sort((leftRow, rightRow) => {
                const leftCell = leftRow.cells[index];
                const rightCell = rightRow.cells[index];
                const leftValue = parseSortableValue(leftCell || document.createElement("td"));
                const rightValue = parseSortableValue(rightCell || document.createElement("td"));
                const result = compareValues(leftValue, rightValue);
                return nextDirection === "asc" ? result : -result;
            });
            rows.forEach(row => body.appendChild(row));
            updateHeaderState(headers, index, nextDirection);
        });
    });
}

window.addEventListener("load", () => {
    document.querySelectorAll("table.sortable-table").forEach(attachSortableTable);
});
