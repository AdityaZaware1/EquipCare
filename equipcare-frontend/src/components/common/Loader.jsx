/**
 * A small spinning circle with a text, shown while data is loading.
 *
 * Usage:
 *   <Loader text="Loading hospitals..." />
 *   <Loader text="Restoring your session..." fullPage />
 *
 * Props:
 *   text     -> message next to the spinner (default "Loading...")
 *   fullPage -> true = center it on the whole screen (used before the app is ready)
 */
function Loader({ text = 'Loading...', fullPage = false }) {
  let className = 'loader';
  if (fullPage) {
    className = 'loader loader-full-page';
  }

  return (
    <div className={className} role="status">
      <span className="loader-spinner" aria-hidden="true"></span>
      <span className="loader-text">{text}</span>
    </div>
  );
}

export default Loader;
