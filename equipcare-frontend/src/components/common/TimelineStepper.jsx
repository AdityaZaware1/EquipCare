import { formatDateTime } from '../../utils/format';

const DONE_MARK = '✓';

// Position of the first step that is not done yet (-1 when every step is done).
function findFirstOpenStep(stepList) {
  for (let index = 0; index < stepList.length; index++) {
    if (!stepList[index].done) {
      return index;
    }
  }
  return -1;
}

// CSS class of one step box: completed (green), active (teal) or plain (grey).
function getStepClass(step, index, activeIndex) {
  if (step.done) {
    return 'timeline-step completed';
  }
  if (index === activeIndex) {
    return 'timeline-step active';
  }
  return 'timeline-step';
}

/**
 * A row of numbered boxes that shows how far a process has come
 * (for example a transfer: Awaiting Logistics → Pickup Scheduled → In Transit → Delivered → Received).
 * Styles: .timeline-stepper / .timeline-step in base.css.
 *
 * Usage:
 *   <TimelineStepper stepList={transfer.timeline} isStopped={transfer.status === 'CANCELLED'} />
 *
 * Props:
 *   stepList  -> list of { step, label, done, at } (exactly what the API sends in "timeline")
 *   isStopped -> true when the process was cancelled or has an exception: then no step is highlighted as "next"
 */
function TimelineStepper({ stepList, isStopped = false }) {
  if (!stepList || stepList.length === 0) {
    return null;
  }

  let activeIndex = findFirstOpenStep(stepList);
  if (isStopped) {
    activeIndex = -1;
  }

  return (
    <div className="timeline-stepper">
      {stepList.map((step, index) => (
        <div key={step.step} className={getStepClass(step, index, activeIndex)}>
          <span className="step-circle">{step.done ? DONE_MARK : index + 1}</span>
          <span className="step-label">{step.label}</span>
          {step.at && <span className="small-text muted-text">{formatDateTime(step.at)}</span>}
        </div>
      ))}
    </div>
  );
}

export default TimelineStepper;
