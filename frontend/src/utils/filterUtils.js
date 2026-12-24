export function matchesQuery(row, query, getters) {
  const q = String(query ?? '').trim().toLowerCase();
  if (!q) return true;
  return getters.some((g) => {
    const val = typeof g === 'function' ? g(row) : row?.[g];
    if (Array.isArray(val)) {
      return val.some((item) => String(item ?? '').toLowerCase().includes(q));
    }
    return String(val ?? '').toLowerCase().includes(q);
  });
}
