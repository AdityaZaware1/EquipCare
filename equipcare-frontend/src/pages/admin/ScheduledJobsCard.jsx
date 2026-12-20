import { useEffect, useState } from 'react';
import StatusBadge from '../../components/common/StatusBadge';
import Loader from '../../components/common/Loader';
import ErrorMessage from '../../components/common/ErrorMessage';
import * as schedulerService from '../../services/schedulerService';
import { useToast } from '../../hooks/useToast';
import { JOB_ENABLED_STATES, SCHEDULER_RUN_STATUSES, SCHEDULER_SERVICES } from '../../constants/scheduler';
import { TOAST_TYPES } from '../../constants/uiSettings';
import { describeCron } from '../../utils/cron';
import { formatDateTime, formatText } from '../../utils/format';
import './ScheduledJobsCard.css';

// Loads the jobs of ONE service. A failure is returned as an error text instead of thrown,
// so one stopped service never hides the jobs of the other two.
async function loadServiceJobs(service) {
  try {
    const jobList = await schedulerService.getSchedulerJobs(service.serviceKey);
    return { service, jobList, error: '' };
  } catch (error) {
    return { service, jobList: [], error: error.message };
  }
}

// Unique key of a job across the three services (used for React keys and the "Running..." button).
function buildJobKey(service, job) {
  return service.serviceKey + '-' + job.jobName;
}

function buildRunMessage(run) {
  return (run.jobLabel || run.jobName) + ': ' + formatText(run.summary) +
    ' (checked ' + run.itemsChecked + ', changed ' + run.itemsChanged + ')';
}

/**
 * "Scheduled Jobs" card on the Admin Dashboard (Phase 7). Shows the background jobs of inventory-, rental- and
 * logistics-service (GET /api/<service>/scheduler/jobs) with their schedule and last run.
 * "Run now" starts a job at once (POST /api/<service>/scheduler/run, trigger MANUAL) — useful for demos and tests.
 */
function ScheduledJobsCard() {
  const { showToast } = useToast();

  const [serviceResults, setServiceResults] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [runningJobKey, setRunningJobKey] = useState(null);

  useEffect(() => {
    loadAllJobs();
  }, []);

  async function loadAllJobs() {
    setIsLoading(true);
    const results = await Promise.all(SCHEDULER_SERVICES.map(loadServiceJobs));
    setServiceResults(results);
    setIsLoading(false);
  }

  async function handleRunNow(service, job) {
    try {
      setRunningJobKey(buildJobKey(service, job));
      const run = await schedulerService.runSchedulerJob(service.serviceKey, job.jobName);
      if (run.status === SCHEDULER_RUN_STATUSES.FAILED) {
        showToast('Job failed — ' + buildRunMessage(run), TOAST_TYPES.ERROR);
      } else {
        showToast('Job finished — ' + buildRunMessage(run));
      }
      await loadAllJobs();
    } catch (error) {
      showToast(error.message, TOAST_TYPES.ERROR);
    } finally {
      setRunningJobKey(null);
    }
  }

  function renderLastRun(lastRun) {
    if (!lastRun) {
      return <span className="muted-text small-text">Never run yet</span>;
    }
    return (
      <div className="scheduled-jobs-last-run">
        <span>
          <StatusBadge status={lastRun.status} /> <StatusBadge status={lastRun.triggerType} />
        </span>
        <span className="mono small-text">{formatDateTime(lastRun.finishedAt || lastRun.startedAt)}</span>
        <span className="small-text muted-text">{formatText(lastRun.summary)}</span>
      </div>
    );
  }

  function renderJobRow(service, job) {
    let enabledState = JOB_ENABLED_STATES.DISABLED;
    if (job.enabled) {
      enabledState = JOB_ENABLED_STATES.ENABLED;
    }
    const jobKey = buildJobKey(service, job);
    const isRunning = runningJobKey === jobKey;
    return (
      <tr key={jobKey}>
        <td>
          <strong>{job.label}</strong>
          <div className="small-text muted-text">{service.label} · <span className="mono">{job.jobName}</span></div>
        </td>
        <td>
          {describeCron(job.cron)}
          <div className="mono small-text muted-text">{job.cron}</div>
        </td>
        <td><StatusBadge status={enabledState} /></td>
        <td>{renderLastRun(job.lastRun)}</td>
        <td>
          <button type="button" className="btn btn-primary btn-xs" disabled={Boolean(runningJobKey)}
            onClick={() => handleRunNow(service, job)}>
            {isRunning ? 'Running...' : 'Run now'}
          </button>
        </td>
      </tr>
    );
  }

  function renderServiceRows(result) {
    if (result.error) {
      return (
        <tr key={result.service.serviceKey + '-error'}>
          <td colSpan="5">
            <ErrorMessage message={result.service.label + ': ' + result.error} />
          </td>
        </tr>
      );
    }
    if (result.jobList.length === 0) {
      return (
        <tr key={result.service.serviceKey + '-empty'}>
          <td colSpan="5" className="muted-text small-text">{result.service.label}: no scheduled jobs.</td>
        </tr>
      );
    }
    return result.jobList.map((job) => renderJobRow(result.service, job));
  }

  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Scheduled Jobs</h2>
          <p className="card-subtitle">Background checks that run on the server (calibration and maintenance due dates, rental due dates, overdue deliveries)</p>
        </div>
        <button type="button" className="btn btn-secondary btn-xs" onClick={loadAllJobs} disabled={isLoading}>Refresh</button>
      </div>

      {isLoading && serviceResults.length === 0 && <Loader text="Loading scheduled jobs..." />}
      {serviceResults.length > 0 && (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Job</th>
                <th>Schedule</th>
                <th>Enabled</th>
                <th>Last Run</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>{serviceResults.map(renderServiceRows)}</tbody>
          </table>
        </div>
      )}
    </div>
  );
}

export default ScheduledJobsCard;
