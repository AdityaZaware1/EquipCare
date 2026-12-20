/**
 * The dark-blue left half of the Sign In and Sign Up pages:
 * EquipCare logo, a subtitle, an info card, and some links at the bottom.
 *
 * Props:
 *   subtitle  -> text under "EQUIPCARE"
 *   cardLabel -> small uppercase title of the info card
 *   cardText  -> paragraph in the info card
 *   cardItems -> list of { title, text } shown as bullet points
 *   children  -> the links/buttons at the bottom
 */
function AuthBrandPanel({ subtitle, cardLabel, cardText, cardItems, children }) {
  return (
    <div className="auth-brand-panel">
      <div className="auth-brand-lockup">
        <div className="auth-brand-icon" aria-hidden="true">
          <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12 2v20M2 12h20" />
            <rect x="4" y="4" width="16" height="16" rx="4" strokeWidth="1.6" />
          </svg>
        </div>
        <div>
          <h1 className="auth-brand-title">EQUIPCARE</h1>
          <p className="auth-brand-subtitle">{subtitle}</p>
        </div>
      </div>

      <div className="auth-principle-card">
        <div className="auth-principle-label">{cardLabel}</div>
        <p className="auth-principle-text">{cardText}</p>
        <ul className="auth-principle-list">
          {cardItems.map((item) => (
            <li key={item.title}>
              <strong>{item.title}:</strong> {item.text}
            </li>
          ))}
        </ul>
      </div>

      <div className="auth-panel-links">{children}</div>
    </div>
  );
}

export default AuthBrandPanel;
