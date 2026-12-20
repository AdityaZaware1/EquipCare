// Helpers for lists that are split into pages (DataTable, the rental catalog cards).

// The page to show when the list may have become shorter (for example after filtering):
// never stay on a page that no longer exists.
export function getSafePage(currentPage, totalItems, pageSize) {
  const totalPages = Math.max(1, Math.ceil(totalItems / pageSize));
  return Math.min(currentPage, totalPages);
}

// The items of one page: page 1 = items 0..pageSize-1, and so on.
export function getPageItems(itemList, currentPage, pageSize) {
  const startIndex = (currentPage - 1) * pageSize;
  return itemList.slice(startIndex, startIndex + pageSize);
}
