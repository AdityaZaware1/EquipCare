/**
 * The "Showing 1–7 of 20 · Prev 1 2 3 Next" bar under a list.
 * Used by DataTable (tables) and by the rental catalog (card grid).
 *
 * Usage:
 *   <Pagination currentPage={page} totalItems={rows.length} pageSize={7} onPageChange={setPage} itemName="units" />
 *
 * Props:
 *   currentPage  -> the page shown now (starts at 1)
 *   totalItems   -> how many items the whole list has
 *   pageSize     -> items per page
 *   onPageChange -> called with the new page number
 *   itemName     -> optional word after the count, for example "units"
 *
 * Shows nothing when everything fits on one page.
 */
function Pagination({ currentPage, totalItems, pageSize, onPageChange, itemName = '' }) {
  if (totalItems <= pageSize) {
    return null;
  }

  const totalPages = Math.ceil(totalItems / pageSize);
  const startIndex = (currentPage - 1) * pageSize;
  const endIndex = Math.min(startIndex + pageSize, totalItems);

  // Builds [1, 2, 3, ...] for the page buttons.
  const pageNumbers = [];
  for (let pageNumber = 1; pageNumber <= totalPages; pageNumber++) {
    pageNumbers.push(pageNumber);
  }

  return (
    <div className="pagination-bar">
      <span className="pagination-info">
        Showing {startIndex + 1}–{endIndex} of {totalItems} {itemName}
      </span>
      <div className="pagination-btns">
        <button type="button" className="page-btn" disabled={currentPage === 1} onClick={() => onPageChange(currentPage - 1)}>
          Prev
        </button>

        {pageNumbers.map((pageNumber) => (
          <button
            key={pageNumber}
            type="button"
            className={pageNumber === currentPage ? 'page-btn active' : 'page-btn'}
            onClick={() => onPageChange(pageNumber)}
          >
            {pageNumber}
          </button>
        ))}

        <button type="button" className="page-btn" disabled={currentPage === totalPages} onClick={() => onPageChange(currentPage + 1)}>
          Next
        </button>
      </div>
    </div>
  );
}

export default Pagination;
