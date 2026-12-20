/**
 * A grey bar with filter inputs (search boxes and dropdowns) above a table.
 *
 * Usage:
 *   const filterFields = [
 *     { name: 'search', label: 'Search', type: 'search', placeholder: 'EQ-VNT-...' },
 *     { name: 'status', label: 'Status', type: 'select', allLabel: 'All Statuses',
 *       options: [{ value: 'AVAILABLE', label: 'Available' }] },
 *   ];
 *   <FilterBar fields={filterFields} values={filterValues} onChange={handleFilterChange} />
 *
 * Props:
 *   fields   -> list of { name, label, type ('search' or 'select'), placeholder?, allLabel?, options? }
 *               For a select, the first option is "allLabel" with the value '' (= no filter).
 *   values   -> object { fieldName: currentValue }
 *   onChange -> called with (fieldName, newValue)
 */
function FilterBar({ fields, values, onChange }) {
  function renderInput(field) {
    const inputId = 'filter-' + field.name;
    const currentValue = values[field.name] || '';

    if (field.type === 'select') {
      return (
        <select id={inputId} value={currentValue} onChange={(event) => onChange(field.name, event.target.value)}>
          <option value="">{field.allLabel || 'All'}</option>
          {field.options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      );
    }

    return (
      <input
        id={inputId}
        type="search"
        value={currentValue}
        placeholder={field.placeholder}
        onChange={(event) => onChange(field.name, event.target.value)}
      />
    );
  }

  return (
    <div className="filter-bar">
      {fields.map((field) => (
        <div key={field.name} className="filter-field">
          <label htmlFor={'filter-' + field.name}>{field.label}</label>
          {renderInput(field)}
        </div>
      ))}
    </div>
  );
}

export default FilterBar;
