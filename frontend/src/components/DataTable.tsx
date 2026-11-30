import type { Key, ReactNode } from 'react';

/** Describes a header and how its cell is rendered for each row. */
export interface DataColumn<Row> {
  header: string;
  render: (row: Row) => ReactNode;
  align?: 'left' | 'right';
}

interface DataTableProps<Row> {
  caption: string;
  columns: readonly DataColumn<Row>[];
  rows: readonly Row[];
  rowKey: (row: Row) => Key;
  emptyMessage: string;
}

/**
 * Renders a scrollable, captioned table for loaded rows, or the provided empty state.
 *
 * @param props columns with unique headers, loaded rows, a stable row key and empty copy
 * @returns A table with scoped headers when rows exist, or a paragraph when they are empty.
 */
export default function DataTable<Row>({ caption, columns, rows, rowKey, emptyMessage }: DataTableProps<Row>) {
  if (rows.length === 0) {
    return <p className="px-5 py-4 text-sm text-gray-600">{emptyMessage}</p>;
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full divide-y divide-gray-200 text-sm">
        <caption className="sr-only">{caption}</caption>
        <thead className="bg-gray-50 text-xs font-semibold uppercase tracking-wide text-gray-600">
          <tr>
            {columns.map(({ header, align }) => (
              <th key={header} scope="col" className={`px-3 py-3 sm:px-5 ${align === 'right' ? 'text-right' : 'text-left'}`}>
                {header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-100">
          {rows.map((row) => (
            <tr key={rowKey(row)}>
              {columns.map(({ header, align, render }) => (
                <td key={header} className={`px-3 py-4 sm:px-5 ${align === 'right' ? 'text-right' : ''}`}>
                  {render(row)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
