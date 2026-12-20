// Removes empty filter values, so the URL only has the filters the user really picked.
// Example: { status: 'PENDING', hospitalId: '' } -> { status: 'PENDING' }
export function removeEmptyValues(filters) {
  const cleanFilters = {};
  for (const name in filters) {
    const value = filters[name];
    if (value !== null && value !== undefined && value !== '') {
      cleanFilters[name] = value;
    }
  }
  return cleanFilters;
}
