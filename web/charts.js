/* Small dependency-free SVG chart helper for the saved health measurements. */
window.NutriCharts = {
    renderLineChart(target, values, { label, color = '#7547bd', unit = '' } = {}) {
        if (!target) return;
        if (!values.length) {
            target.replaceChildren(Object.assign(document.createElement('p'), {
                className: 'empty-state', textContent: 'No saved measurements yet. Save a weight entry to build this chart.'
            }));
            return;
        }
        const width = 720, height = 250, left = 52, right = 18, top = 20, bottom = 42;
        const plotW = width - left - right, plotH = height - top - bottom;
        const raw = values.map(item => Number(item.value)).filter(Number.isFinite);
        if (!raw.length) return;
        let min = Math.min(...raw), max = Math.max(...raw);
        const spread = max - min || Math.max(max * .08, 1);
        min = Math.max(0, min - spread * .18); max += spread * .18;
        const x = index => left + (values.length === 1 ? plotW / 2 : index * plotW / (values.length - 1));
        const y = value => top + (max - Number(value)) / (max - min) * plotH;
        const points = values.map((item, index) => ({ ...item, px: x(index), py: y(item.value) }));
        let line = `M${points[0].px.toFixed(1)},${points[0].py.toFixed(1)}`;
        for (let index = 0; index < points.length - 1; index++) {
            const previous = points[Math.max(0, index - 1)], current = points[index];
            const next = points[index + 1], after = points[Math.min(points.length - 1, index + 2)];
            const c1x = current.px + (next.px - previous.px) / 6;
            const c1y = current.py + (next.py - previous.py) / 6;
            const c2x = next.px - (after.px - current.px) / 6;
            const c2y = next.py - (after.py - current.py) / 6;
            line += ` C${c1x.toFixed(1)},${c1y.toFixed(1)} ${c2x.toFixed(1)},${c2y.toFixed(1)} ${next.px.toFixed(1)},${next.py.toFixed(1)}`;
        }
        const area = `${line} L${points.at(-1).px.toFixed(1)},${(top + plotH).toFixed(1)} L${points[0].px.toFixed(1)},${(top + plotH).toFixed(1)} Z`;
        const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
        svg.setAttribute('viewBox', `0 0 ${width} ${height}`);
        svg.setAttribute('role', 'img');
        svg.setAttribute('aria-label', `${label || 'Measurement'} chart with ${values.length} saved measurements`);
        const add = (name, attrs = {}, text = '') => {
            const el = document.createElementNS(svg.namespaceURI, name);
            Object.entries(attrs).forEach(([key, value]) => el.setAttribute(key, value));
            if (text) el.textContent = text;
            svg.append(el); return el;
        };
        add('title', {}, `${label || 'Measurement'} over time`);
        for (let tick = 0; tick <= 4; tick++) {
            const yy = top + tick * plotH / 4;
            const value = max - tick * (max - min) / 4;
            add('line', { x1: left, x2: width - right, y1: yy, y2: yy, class: 'chart-gridline' });
            add('text', { x: left - 9, y: yy + 4, 'text-anchor': 'end', class: 'chart-axis-label' }, value.toFixed(1));
        }
        add('path', { d: area, fill: color, opacity: '.10' });
        add('path', { d: line, fill: 'none', stroke: color, 'stroke-width': '3', 'stroke-linecap': 'round', 'stroke-linejoin': 'round' });
        const labelStep = Math.max(1, Math.ceil(points.length / 5));
        points.forEach((point, index) => {
            const circle = add('circle', { cx: point.px, cy: point.py, r: points.length > 24 ? 3 : 4.5, fill: '#fff', stroke: color, 'stroke-width': '2.5', tabindex: '0' });
            const tooltip = document.createElementNS(svg.namespaceURI, 'title');
            tooltip.textContent = `${point.date}: ${Number(point.value).toFixed(1)} ${unit}`;
            circle.append(tooltip);
            if (index % labelStep === 0 || index === points.length - 1) {
                const date = new Date(`${point.date}T12:00:00`);
                const dateLabel = Number.isNaN(date.getTime()) ? point.date : date.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
                add('text', { x: point.px, y: height - 12, 'text-anchor': 'middle', class: 'chart-axis-label' }, dateLabel);
            }
            circle.setAttribute('aria-label', `${point.date}: ${Number(point.value).toFixed(1)} ${unit}`);
        });
        target.replaceChildren(svg);
    }
};
