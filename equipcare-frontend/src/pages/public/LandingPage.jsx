import { Link } from 'react-router-dom';
import { MENUS } from '../../constants/menus';
import { ROUTE_PATHS } from '../../constants/routePaths';
import './LandingPage.css';

// Shown in the footer copyright line.
const CURRENT_YEAR = new Date().getFullYear();

// The four small facts in the hero box. The landing page is public (no logged-in user), so it shows no live
// numbers: the portal count is counted from the menus, the others are features, not made-up statistics.
const HERO_STATS = [
  { value: String(Object.keys(MENUS).length), label: 'Role Portals' },
  { value: 'Tracked', label: 'Calibration' },
  { value: 'OTP', label: 'Verified Delivery' },
  { value: '24/7', label: 'Care Support' },
];

/**
 * The public home page ("/"), ported from EquipCare_Updated/index.html.
 * It explains the platform and links to Sign In and Sign Up.
 */
function LandingPage() {
  return (
    <div className="landing-page">
      <LandingNav />
      <LandingHero />
      <LandingMottoAndShowcase />
      <LandingCatalogTeaser />
      <LandingPortals />
      <LandingFooter />
    </div>
  );
}

function LandingNav() {
  return (
    <header className="landing-nav">
      <Link to={ROUTE_PATHS.LANDING} className="landing-brand">
        <div className="landing-brand-badge">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round">
            <path d="M12 3v18M3 12h18" />
          </svg>
        </div>
        <div>
          <strong className="landing-brand-name">EQUIPCARE</strong>
          <span className="landing-brand-tagline">Medical Equipment Sharing &amp; Care</span>
        </div>
      </Link>

      <nav className="landing-nav-links" aria-label="Primary Navigation">
        <a href="#motto">Our Motto</a>
        <a href="#showcase">Clinical Care</a>
        <a href="#catalog">Equipment Catalog</a>
        <a href="#portals">Role Portals</a>
      </nav>

      <div className="landing-nav-actions">
        <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary">
          Sign In
        </Link>
        <Link to={ROUTE_PATHS.SIGN_UP} className="btn btn-primary">
          Register Now
        </Link>
      </div>
    </header>
  );
}

function LandingHero() {
  return (
    <section className="landing-hero">
      <div className="landing-wrap landing-hero-grid">
        <div>
          <span className="landing-motto-pill">OUR MOTTO: ZERO DELAY IN CRITICAL CARE</span>
          <h1>Right Medical Equipment, Right Hospital, Right On Time</h1>
          <p>
            EquipCare unites hospital networks, biomedical engineers, and healthcare partners on one simple platform—ensuring
            life-saving medical devices are always calibrated, tracked, and ready where patients need them most.
          </p>
          <div className="landing-hero-actions">
            <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-primary landing-hero-btn">
              → Sign In to Portal
            </Link>
            <Link to={ROUTE_PATHS.SIGN_UP} className="btn btn-ghost landing-hero-btn landing-hero-btn-outline">
              + External Renter Sign Up
            </Link>
          </div>
        </div>

        <div className="landing-hero-visual">
          <HeroNetworkIllustration />
          <div className="landing-stat-strip">
            {HERO_STATS.map((stat) => (
              <div key={stat.label} className="landing-stat-mini">
                <strong>{stat.value}</strong>
                <span>{stat.label}</span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}

// The big picture in the hero: a central hospital connected to 3 boxes.
function HeroNetworkIllustration() {
  return (
    <svg viewBox="0 0 460 250" width="100%" role="img" aria-label="Connected Hospital Equipment Care Network Illustration">
      <defs>
        <linearGradient id="landingHeroCard" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#0f766e" stopOpacity="0.35" />
          <stop offset="100%" stopColor="#0284c7" stopOpacity="0.25" />
        </linearGradient>
      </defs>
      <rect x="8" y="8" width="444" height="234" rx="16" fill="url(#landingHeroCard)" stroke="#5eead4" strokeOpacity="0.4" />
      <rect x="195" y="34" width="70" height="70" rx="16" fill="#0d9488" />
      <path d="M230 50v38M211 69h38" stroke="#ffffff" strokeWidth="7" strokeLinecap="round" />
      <path d="M195 75 L95 145 M265 75 L365 145 M230 104 L230 155" stroke="#99f6e4" strokeWidth="2.5" strokeDasharray="5 5" />

      <rect x="28" y="142" width="124" height="78" rx="12" fill="#0b2239" stroke="#5eead4" strokeOpacity="0.5" />
      <polyline points="46,178 64,178 72,162 82,192 92,172 102,178 134,178" fill="none" stroke="#2dd4bf" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
      <text x="90" y="208" textAnchor="middle" fill="#e2e8f0" fontSize="11" fontWeight="700" fontFamily="Inter,sans-serif">
        ICU &amp; Life Support
      </text>

      <rect x="168" y="142" width="124" height="78" rx="12" fill="#0b2239" stroke="#5eead4" strokeOpacity="0.5" />
      <circle cx="230" cy="174" r="15" fill="#059669" />
      <path d="M223 174l5 5 10-10" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
      <text x="230" y="208" textAnchor="middle" fill="#e2e8f0" fontSize="11" fontWeight="700" fontFamily="Inter,sans-serif">
        Calibration Tracked
      </text>

      <rect x="308" y="142" width="124" height="78" rx="12" fill="#0b2239" stroke="#5eead4" strokeOpacity="0.5" />
      <rect x="344" y="162" width="38" height="22" rx="4" fill="#38bdf8" />
      <rect x="382" y="168" width="16" height="16" rx="3" fill="#bae6fd" />
      <circle cx="354" cy="187" r="5" fill="#fff" />
      <circle cx="388" cy="187" r="5" fill="#fff" />
      <text x="370" y="208" textAnchor="middle" fill="#e2e8f0" fontSize="11" fontWeight="700" fontFamily="Inter,sans-serif">
        OTP Fleet Delivery
      </text>
    </svg>
  );
}

function LandingMottoAndShowcase() {
  return (
    <section className="landing-section landing-section-white" id="motto">
      <div className="landing-wrap">
        <div className="landing-motto-banner">
          <span className="pill pill-teal">OUR PURPOSE &amp; MOTTO</span>
          <h2 className="landing-motto-quote">
            “Every Minute Counts in Healthcare — No Patient Should Wait for Essential Medical Equipment.”
          </h2>
          <p className="muted-text landing-motto-text">
            We bridge idle medical inventory and urgent clinical demand across hospital branches and partner clinics through
            transparent tracking, strict biomedical safety checks, and fast doorstep logistics.
          </p>
        </div>

        <div className="landing-heading" id="showcase">
          <h2>Built for Real-World Healthcare Teams</h2>
          <p>Visualizing how EquipCare protects clinical readiness from central inventory to patient bedside.</p>
        </div>

        <div className="landing-gallery-grid">
          <article className="landing-visual-card">
            <div className="landing-visual-art landing-visual-art-green">
              <svg viewBox="0 0 260 150" width="220" height="130" aria-hidden="true">
                <rect x="30" y="20" width="200" height="110" rx="14" fill="#ffffff" stroke="#0d9488" strokeWidth="2" />
                <rect x="50" y="38" width="95" height="58" rx="8" fill="#0f2942" />
                <polyline points="60,68 76,68 83,50 92,84 101,60 110,68 134,68" fill="none" stroke="#14b8a6" strokeWidth="3" strokeLinecap="round" />
                <circle cx="182" cy="56" r="14" fill="#ccfbf1" />
                <path d="M182 49v14M175 56h14" stroke="#0f766e" strokeWidth="3" strokeLinecap="round" />
                <rect x="160" y="82" width="48" height="10" rx="5" fill="#99f6e4" />
                <rect x="50" y="108" width="160" height="8" rx="4" fill="#e2e8f0" />
              </svg>
            </div>
            <div className="landing-visual-body">
              <h3>Critical Care &amp; Diagnostic Readiness</h3>
              <p>Real-time visibility into ventilators, multiparameter monitors, ultrasound units, and infusion pumps across every ward.</p>
            </div>
          </article>

          <article className="landing-visual-card">
            <div className="landing-visual-art landing-visual-art-blue">
              <svg viewBox="0 0 260 150" width="220" height="130" aria-hidden="true">
                <rect x="30" y="20" width="200" height="110" rx="14" fill="#ffffff" stroke="#0284c7" strokeWidth="2" />
                <circle cx="95" cy="75" r="34" fill="#e0f2fe" stroke="#0284c7" strokeWidth="2.5" />
                <path d="M81 75l10 10 20-20" fill="none" stroke="#0284c7" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
                <rect x="145" y="48" width="65" height="12" rx="6" fill="#bae6fd" />
                <rect x="145" y="69" width="52" height="10" rx="5" fill="#e2e8f0" />
                <rect x="145" y="88" width="60" height="10" rx="5" fill="#e2e8f0" />
              </svg>
            </div>
            <div className="landing-visual-body">
              <h3>Certified Safety &amp; Calibration</h3>
              <p>Automated safety locks ensure only inspected, calibrated, and maintenance-cleared devices are ever dispatched to patients.</p>
            </div>
          </article>

          <article className="landing-visual-card">
            <div className="landing-visual-art landing-visual-art-amber">
              <svg viewBox="0 0 260 150" width="220" height="130" aria-hidden="true">
                <rect x="30" y="20" width="200" height="110" rx="14" fill="#ffffff" stroke="#d97706" strokeWidth="2" />
                <rect x="52" y="54" width="92" height="44" rx="8" fill="#0f2942" />
                <path d="M144 68h30l16 16v14h-46z" fill="#0d9488" />
                <circle cx="78" cy="102" r="11" fill="#334155" />
                <circle cx="168" cy="102" r="11" fill="#334155" />
                <path d="M74 40h112" stroke="#f59e0b" strokeWidth="3" strokeDasharray="6 4" strokeLinecap="round" />
              </svg>
            </div>
            <div className="landing-visual-body">
              <h3>OTP-Verified Medical Logistics</h3>
              <p>End-to-end shipment tracking with secure 6-digit handover OTP verification between dispatch fleets and receiving hospitals.</p>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}

// The prototype showed rental items from the browser's demo database here.
// The real catalog (rental-service) is shown after signing in, so this public page invites users to sign up.
function LandingCatalogTeaser() {
  return (
    <section className="landing-section" id="catalog">
      <div className="landing-wrap">
        <div className="landing-heading">
          <h2>Explore Medical Equipment</h2>
          <p>Browse available hospital-grade devices by name or clinical category.</p>
        </div>

        <div className="card landing-catalog-card">
          <p className="muted-text">
            Ventilators, ECG monitors, infusion pumps, wheelchairs and more — certified and ready to rent. Create a free
            External Renter account to browse the full catalog and place rental requests.
          </p>
          <div className="landing-catalog-actions">
            <Link to={ROUTE_PATHS.SIGN_UP} className="btn btn-primary">
              Create Renter Account
            </Link>
            <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary">
              Sign In
            </Link>
          </div>
        </div>
      </div>
    </section>
  );
}

function LandingPortals() {
  return (
    <section className="landing-section landing-section-white-top" id="portals">
      <div className="landing-wrap">
        <div className="landing-heading">
          <h2>Dedicated Portals for Every Role</h2>
          <p>Simple, focused workspaces designed so anyone can operate with confidence.</p>
        </div>

        <div className="grid-3">
          <div className="card landing-portal-card">
            <div className="card-body form-stack">
              <h3>External Renters</h3>
              <p className="muted-text">Clinics and care centers can register, browse equipment, place rental orders, and track delivery.</p>
              <div className="landing-portal-actions">
                <Link to={ROUTE_PATHS.SIGN_UP} className="btn btn-primary btn-sm">
                  Sign Up
                </Link>
                <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary btn-sm">
                  Sign In
                </Link>
              </div>
            </div>
          </div>

          <div className="card landing-portal-card landing-portal-card-blue">
            <div className="card-body form-stack">
              <h3>Hospital &amp; Field Teams</h3>
              <p className="muted-text">
                Hospital Managers, Maintenance Engineers, and Logistics Drivers manage stock, service, and OTP handovers.
              </p>
              <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary btn-sm">
                Open Operations Sign In
              </Link>
            </div>
          </div>

          <div className="card landing-portal-card landing-portal-card-navy">
            <div className="card-body form-stack">
              <h3>Central Administration</h3>
              <p className="muted-text">
                Group Admin and Centralized Inventory Manager oversee branches, reserves, and inter-hospital sharing.
              </p>
              <Link to={ROUTE_PATHS.SIGN_IN} className="btn btn-secondary btn-sm">
                Open Admin Sign In
              </Link>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}

function LandingFooter() {
  return (
    <footer className="app-footer">
      <div className="footer-links">
        <a href="#motto">Our Motto</a>
        <a href="#showcase">Clinical Care</a>
        <a href="#catalog">Equipment Catalog</a>
        <Link to={ROUTE_PATHS.SIGN_IN}>Staff Login</Link>
        <Link to={ROUTE_PATHS.SIGN_UP}>Renter Sign Up</Link>
      </div>
      <div className="small-text muted-text">&copy; {CURRENT_YEAR} EquipCare Health Network &middot; Right Equipment, Right Time.</div>
    </footer>
  );
}

export default LandingPage;
