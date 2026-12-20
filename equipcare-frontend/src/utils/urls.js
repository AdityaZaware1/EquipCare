// Small helper to build links with query values, for example
//   buildPathWithQuery('/inventory/equipment', { pool: 'FIXED_RESERVE' })
//   -> '/inventory/equipment?pool=FIXED_RESERVE'
// Empty values are left out.

export function buildPathWithQuery(path, queryValues) {
  const searchParams = new URLSearchParams();
  for (const name in queryValues) {
    const value = queryValues[name];
    if (value !== null && value !== undefined && value !== '') {
      searchParams.set(name, value);
    }
  }
  const queryText = searchParams.toString();
  if (queryText === '') {
    return path;
  }
  return path + '?' + queryText;
}
