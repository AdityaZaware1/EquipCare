import { STATUS_DISPLAY, UNKNOWN_STATUS_TONE } from '../../constants/statuses';

/**
 * A small coloured label for a status, for example a green "Available".
 *
 * Usage:
 *   <StatusBadge status="AVAILABLE" />
 *
 * The text and colour come from constants/statuses.js.
 * If the status is not in that list, we show the raw value in grey.
 */
function StatusBadge({ status }) {
  const display = STATUS_DISPLAY[status];

  const label = display ? display.label : status;
  const tone = display ? display.tone : UNKNOWN_STATUS_TONE;

  return <span className={'pill pill-' + tone}>{label}</span>;
}

export default StatusBadge;
