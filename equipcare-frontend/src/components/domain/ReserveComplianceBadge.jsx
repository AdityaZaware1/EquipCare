/**
 * Shows whether a hospital reserve rule is met, for example a green "OK (2/2)" or a red "BELOW (1/2)".
 * The numbers come from the server's live check (ReserveResponse):
 *   usableCount     -> units that can really be used now (the rule is judged on this number)
 *   requiredMinimum -> how many usable units the rule needs
 *   currentCount    -> all units of that kind at the hospital (usable or not)
 *   violated        -> true when usableCount < requiredMinimum
 *
 * Usage:
 *   <ReserveComplianceBadge reserve={reserve} />
 *
 * Props:
 *   reserve   -> a ReserveResponse from the API
 *   okText    -> text when the rule is met (default "OK")
 *   belowText -> text when the rule is broken (default "BELOW")
 */
function ReserveComplianceBadge({ reserve, okText = 'OK', belowText = 'BELOW' }) {
  const counts = '(' + reserve.usableCount + '/' + reserve.requiredMinimum + ')';
  const detailText = 'Usable ' + reserve.usableCount + ' of ' + reserve.currentCount + ' • needs ' + reserve.requiredMinimum;

  let pill = <span className="pill pill-green">{okText + ' ' + counts}</span>;
  if (reserve.violated) {
    pill = <span className="pill pill-red">{belowText + ' ' + counts}</span>;
  }

  return (
    <div>
      {pill}
      <div className="small-text muted-text">{detailText}</div>
    </div>
  );
}

export default ReserveComplianceBadge;
