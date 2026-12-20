// Background jobs of inventory-, rental- and logistics-service (docs/phase-7-api-contract.md section 1).
// Each service has the same three endpoints; serviceKey says which one to call ('inventory', 'rental', 'logistics').
// Group Admin only.

import api from './api';
import { API_PATHS } from '../constants/apiPaths';

// Returns [{ jobName, label, cron, enabled, lastRun }] (lastRun is a SchedulerRunResponse or null).
export async function getSchedulerJobs(serviceKey) {
  const response = await api.get(API_PATHS.SCHEDULER_JOBS(serviceKey));
  return response.data;
}

// The latest runs, newest first.
export async function getSchedulerRuns(serviceKey, limit) {
  const response = await api.get(API_PATHS.SCHEDULER_RUNS(serviceKey), { params: { limit } });
  return response.data;
}

// Runs the job now (trigger MANUAL) and returns the finished SchedulerRunResponse.
export async function runSchedulerJob(serviceKey, jobName) {
  const response = await api.post(API_PATHS.SCHEDULER_RUN(serviceKey), { jobName });
  return response.data;
}
