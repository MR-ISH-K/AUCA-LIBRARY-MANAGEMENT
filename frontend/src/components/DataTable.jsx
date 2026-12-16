import EmptyState from './EmptyState';

/** columns: [{ key, label, render?(row) }] */
export default function DataTable({ columns, rows, emptyTitle = 'Nothing here yet', emptyText }) {
  if (!rows || rows.length === 0) return <EmptyState title={emptyTitle} text={emptyText} />;
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.key}>{c.label}</th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, i) => (
            <tr key={row.id ?? i}>
              {columns.map((c) => (
                <td key={c.key} className={c.className}>{c.render ? c.render(row) : row[c.key]}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
