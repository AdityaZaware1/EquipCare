import { useState } from 'react';
import Pagination from './Pagination';
import { getPageItems, getSafePage } from '../../utils/pagination';

const DEFAULT_PAGE_SIZE = 7;

/**
 * A table with page numbers at the bottom. Used for every list in the app.
 *
 * Usage:
 *   const columns = [
 *     { key: 'hospitalCode', label: 'Code' },
 *     { key: 'hospitalName', label: 'Name' },
 *     { key: 'status', label: 'Status', render: (row) => <StatusBadge status={row.status} /> },
 *   ];
 *   <DataTable columns={columns} rows={hospitals} rowKey="hospitalId" />
 *
 * Props:
 *   columns   -> list of { key, label, render? }. "render" is optional, for custom cells (buttons, badges).
 *   rows      -> the list of data objects
 *   rowKey    -> name of the field that is unique for each row (for example "hospitalId")
 *   pageSize  -> rows per page (default 7, same as the prototype)
 *   emptyText -> message when there are no rows
 */
function DataTable({ columns, rows, rowKey, pageSize = DEFAULT_PAGE_SIZE, emptyText = 'No records found.' }) {
  const [currentPage, setCurrentPage] = useState(1);

  // If the list got shorter (for example after filtering), do not stay on a page that no longer exists.
  const safePage = getSafePage(currentPage, rows.length, pageSize);

  const rowsOnThisPage = getPageItems(rows, safePage, pageSize);

  // Shows the value of one cell: the custom render function if given, otherwise the plain value.
  function renderCell(column, row) {
    if (column.render) {
      return column.render(row);
    }
    return row[column.key];
  }

  return (
    <div>
      <div className="table-wrap">
        <table className="data-table">
          <thead>
            <tr>
              {columns.map((column) => (
                <th key={column.key}>{column.label}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rowsOnThisPage.length === 0 && (
              <tr>
                <td colSpan={columns.length} className="empty-state">
                  {emptyText}
                </td>
              </tr>
            )}

            {rowsOnThisPage.map((row) => (
              <tr key={row[rowKey]}>
                {columns.map((column) => (
                  <td key={column.key}>{renderCell(column, row)}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <Pagination currentPage={safePage} totalItems={rows.length} pageSize={pageSize} onPageChange={setCurrentPage} />
    </div>
  );
}

export default DataTable;
