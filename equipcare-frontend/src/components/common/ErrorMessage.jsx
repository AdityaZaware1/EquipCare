/**
 * A red box with an error message. Shows nothing when there is no message.
 *
 * Usage:
 *   <ErrorMessage message={errorMessage} />
 *   <ErrorMessage message={errorMessage} onRetry={loadHospitals} />
 *
 * Props:
 *   message -> the text to show ('' or null = show nothing)
 *   onRetry -> optional; if given, a "Try again" button is shown
 */
function ErrorMessage({ message, onRetry }) {
  if (!message) {
    return null;
  }

  return (
    <div className="form-error error-message" role="alert">
      <span>{message}</span>
      {onRetry && (
        <button type="button" className="btn btn-secondary btn-xs" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}

export default ErrorMessage;
