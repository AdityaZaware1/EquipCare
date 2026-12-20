import { CHART_COLORS } from '../../constants/chartColors';
import './charts.css';

// Size of the drawing (the same numbers as the prototype's Charts.donut).
const SVG_SIZE = 150;
const CENTER = SVG_SIZE / 2;
const RADIUS = 56;
const RING_WIDTH = 18;
const CIRCUMFERENCE = 2 * Math.PI * RADIUS;
// SVG circles start drawing at "3 o'clock"; we turn them so the first segment starts at "12 o'clock".
const START_ROTATION = 'rotate(-90 ' + CENTER + ' ' + CENTER + ')';
const PERCENT = 100;

function getTotal(segments) {
  let total = 0;
  for (const segment of segments) {
    total = total + segment.value;
  }
  return total;
}

// Works out where each coloured piece of the ring starts and how long it is.
function buildRingPieces(segments, total) {
  const pieces = [];
  let alreadyDrawnLength = 0;
  for (const segment of segments) {
    const pieceLength = (segment.value / total) * CIRCUMFERENCE;
    pieces.push({ ...segment, pieceLength, startOffset: alreadyDrawnLength });
    alreadyDrawnLength = alreadyDrawnLength + pieceLength;
  }
  return pieces;
}

function getPercent(value, total) {
  if (total === 0) {
    return 0;
  }
  return Math.round((value / total) * PERCENT);
}

/**
 * A ring chart with the total in the middle and a legend next to it.
 * Hand-written SVG, ported from the prototype (EquipCare_Updated/shared/core.js -> Charts.donut).
 *
 * Usage:
 *   <DonutChart
 *     segments={[{ label: 'Available', value: 6, color: CHART_COLORS.GREEN }]}
 *     centerText="Units"
 *     ariaLabel="Operational status"
 *   />
 *
 * Props:
 *   segments   -> list of { label, value, color }
 *   centerText -> small text under the total
 *   ariaLabel  -> description for screen readers
 */
function DonutChart({ segments, centerText, ariaLabel }) {
  const total = getTotal(segments);
  let ringPieces = [];
  if (total > 0) {
    ringPieces = buildRingPieces(segments, total);
  }

  return (
    <div className="chart-wrap">
      <svg width={SVG_SIZE} height={SVG_SIZE} viewBox={'0 0 ' + SVG_SIZE + ' ' + SVG_SIZE} role="img" aria-label={ariaLabel}>
        {total === 0 && (
          <circle cx={CENTER} cy={CENTER} r={RADIUS} fill="none" stroke={CHART_COLORS.EMPTY} strokeWidth={RING_WIDTH} />
        )}

        {ringPieces.map((piece) => (
          <circle
            key={piece.label}
            cx={CENTER}
            cy={CENTER}
            r={RADIUS}
            fill="none"
            stroke={piece.color}
            strokeWidth={RING_WIDTH}
            strokeDasharray={piece.pieceLength + ' ' + CIRCUMFERENCE}
            strokeDashoffset={-piece.startOffset}
            transform={START_ROTATION}
          >
            <title>{piece.label + ': ' + piece.value}</title>
          </circle>
        ))}

        <text x={CENTER} y={CENTER - 3} textAnchor="middle" className="donut-chart-total">
          {total}
        </text>
        <text x={CENTER} y={CENTER + 15} textAnchor="middle" className="donut-chart-caption">
          {centerText}
        </text>
      </svg>

      <div className="chart-legend">
        {segments.map((segment) => (
          <div key={segment.label} className="legend-row">
            <div className="legend-left">
              {/* Inline style is fine here: the colour comes from the data. */}
              <span className="legend-swatch" style={{ background: segment.color }}></span>
              <span>{segment.label}</span>
            </div>
            <strong>
              {segment.value} <span className="muted-text small-text">({getPercent(segment.value, total)}%)</span>
            </strong>
          </div>
        ))}
      </div>
    </div>
  );
}

export default DonutChart;
