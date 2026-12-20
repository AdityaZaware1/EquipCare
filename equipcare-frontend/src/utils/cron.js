// Turns a Spring cron text into words for the Admin Dashboard's "Scheduled Jobs" card.
// Spring cron has 6 parts: second minute hour day-of-month month day-of-week.
// Only the two shapes our jobs use are translated; anything else is shown as it is.

const SPRING_CRON_PART_COUNT = 6;
const ANY_VALUE = '*';

function isWholeNumber(text) {
  return /^\d+$/.test(text);
}

function twoDigits(text) {
  return String(text).padStart(2, '0');
}

// "0 0 1 * * *" -> "Daily at 01:00", "0 0 * * * *" -> "Every hour at :00", other -> the cron text itself.
export function describeCron(cronText) {
  if (!cronText) {
    return '—';
  }
  const parts = cronText.trim().split(/\s+/);
  if (parts.length !== SPRING_CRON_PART_COUNT) {
    return cronText;
  }

  const [second, minute, hour, dayOfMonth, month, dayOfWeek] = parts;
  const runsEveryDay = dayOfMonth === ANY_VALUE && month === ANY_VALUE && dayOfWeek === ANY_VALUE;
  if (!runsEveryDay || !isWholeNumber(second) || !isWholeNumber(minute)) {
    return cronText;
  }

  if (hour === ANY_VALUE) {
    return 'Every hour at :' + twoDigits(minute);
  }
  if (isWholeNumber(hour)) {
    return 'Daily at ' + twoDigits(hour) + ':' + twoDigits(minute);
  }
  return cronText;
}
