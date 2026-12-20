/**
 * Placeholder shown for every page that is not built yet.
 * Each real page will replace this, phase by phase (see docs/00-MASTER-PLAN.md).
 *
 * Props:
 *   menuItem -> the sidebar item for this page ({ label, path, phase })
 */
function ComingSoonPage({ menuItem }) {
  return (
    <div className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">{menuItem.label}</h2>
          <p className="card-subtitle">Route: {menuItem.path}</p>
        </div>
      </div>
      <div className="card-body">
        <div className="callout callout-info">
          {/* The text is wrapped in one <span> because .callout is a flex box: without it, every piece of text becomes a separate item. */}
          <span>
            This page will be built in <strong>Phase {menuItem.phase}</strong>. The layout, sidebar and routing around it are already working.
          </span>
        </div>
      </div>
    </div>
  );
}

export default ComingSoonPage;
