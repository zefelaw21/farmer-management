import { EmptyState, LoadingState } from './CommonUi';

export function DataTable({ columns, rows, loading, emptyMessage, rowKey = 'id' }) {
  if (loading) {
    return <LoadingState />;
  }
  if (!rows || rows.length === 0) {
    return <EmptyState message={emptyMessage} />;
  }

  return (
    <div className="table-wrap">
      <table className="data-table">
        <thead>
          <tr>
            {columns.map((col) => (
              <th key={col.key}>{col.label}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, idx) => (
            <tr key={(typeof rowKey === 'function' ? rowKey(row) : row[rowKey]) ?? idx}>
              {columns.map((col) => (
                <td key={col.key} className={col.numeric ? 'num' : undefined}>
                  {col.render ? col.render(row) : (row[col.key] ?? '—')}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
