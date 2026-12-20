import './NotBookableReasons.css';

/**
 * The list of reasons why a rental catalog item cannot be booked right now
 * (the server sends them in "notBookableReasons", for example "Sanitization pending").
 * Shows nothing when the item is bookable or there are no reasons.
 *
 * Usage:
 *   <NotBookableReasons catalogItem={item} />
 *   <NotBookableReasons catalogItem={item} asCallout />   -> inside a red callout box (details pages)
 *
 * Props:
 *   catalogItem -> a CatalogItemResponse
 *   asCallout   -> true = red box with a title; false (default) = small red list (tables, cards)
 */
function NotBookableReasons({ catalogItem, asCallout = false }) {
  const reasonList = catalogItem.notBookableReasons || [];
  if (catalogItem.bookable || reasonList.length === 0) {
    return null;
  }

  const list = (
    <ul className="not-bookable-reasons">
      {reasonList.map((reason) => (
        <li key={reason}>{reason}</li>
      ))}
    </ul>
  );

  if (!asCallout) {
    return list;
  }

  return (
    <div className="callout callout-danger">
      <span>
        <strong>This equipment cannot be requested right now:</strong>
        {list}
      </span>
    </div>
  );
}

export default NotBookableReasons;
