/**
 * A panel that slides in from the right side, with a dark background behind it.
 * Used for "details" views (for example the asset details).
 *
 * Usage:
 *   <Drawer isOpen={isDrawerOpen} kicker="ASSET RECORD" title="EQ-VNT-000001" onClose={closeDrawer}>
 *     ...content...
 *   </Drawer>
 *
 * Props:
 *   isOpen   -> show or hide the drawer
 *   kicker   -> small coloured text above the title (optional)
 *   title    -> big title in the drawer header
 *   onClose  -> called when the user clicks the X or the dark background
 *   children -> the content of the drawer
 */
function Drawer({ isOpen, kicker, title, onClose, children }) {
  if (!isOpen) {
    return null;
  }

  return (
    <>
      <div className="drawer-backdrop" onClick={onClose}></div>
      <aside className="detail-drawer" role="dialog" aria-modal="true" aria-label={title}>
        <div className="drawer-header">
          <div>
            {kicker && <div className="drawer-kicker">{kicker}</div>}
            <h3 className="drawer-title">{title}</h3>
          </div>
          <button type="button" className="icon-btn" aria-label="Close" onClick={onClose}>
            &times;
          </button>
        </div>
        <div className="drawer-body">{children}</div>
      </aside>
    </>
  );
}

export default Drawer;
