const FULL_WIDTH_PERCENT = 100;

// The longest bar is 100% wide; the others are compared to it.
function getLargestValue(items) {
  let largestValue = 1;
  for (const item of items) {
    if (item.value > largestValue) {
      largestValue = item.value;
    }
  }
  return largestValue;
}

/**
 * Horizontal bars, one per item, with the label and the number above each bar.
 * Ported from the prototype (EquipCare_Updated/shared/core.js -> Charts.bars).
 *
 * Usage:
 *   <BarList items={[{ label: 'Fixed Reserve', value: 4, color: CHART_COLORS.NAVY }]} />
 *
 * Props:
 *   items -> list of { label, value, color }
 */
function BarList({ items }) {
  const largestValue = getLargestValue(items);

  return (
    <div>
      {items.map((item) => {
        const widthPercent = Math.round((item.value / largestValue) * FULL_WIDTH_PERCENT);
        return (
          <div key={item.label} className="bar-row">
            <div className="bar-meta">
              <span>{item.label}</span>
              <span>{item.value}</span>
            </div>
            <div className="bar-track">
              {/* Inline style is fine here: the width and colour come from the data. */}
              <div className="bar-fill" style={{ width: widthPercent + '%', background: item.color }}></div>
            </div>
          </div>
        );
      })}
    </div>
  );
}

export default BarList;
