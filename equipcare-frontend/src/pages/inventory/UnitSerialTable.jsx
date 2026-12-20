import { REGISTRATION_CONDITION_OPTIONS } from '../../constants/inventory';
import { getStatusLabel } from '../../constants/statuses';
import { getInputClass } from '../../utils/validators';

const EMPTY_SERIAL_ERROR = 'Serial number is required';

/**
 * One row per unit being registered: a serial number box and a condition dropdown
 * (Add Equipment page, section B). The asset IDs are created by the server when the form is saved.
 *
 * Props:
 *   unitList       -> list of { serialNumber, condition }
 *   highlightEmpty -> true = show empty serial boxes in red (after a failed save)
 *   onUnitChange   -> called with (rowIndex, fieldName, newValue)
 */
function UnitSerialTable({ unitList, highlightEmpty, onUnitChange }) {
  function getSerialInputClass(unit) {
    if (highlightEmpty && unit.serialNumber.trim() === '') {
      return getInputClass(EMPTY_SERIAL_ERROR);
    }
    return '';
  }

  return (
    <div className="table-wrap">
      <table className="data-table">
        <thead>
          <tr>
            <th>#</th>
            <th>Serial Number *</th>
            <th>Initial Condition</th>
          </tr>
        </thead>
        <tbody>
          {unitList.map((unit, rowIndex) => (
            // The row position is the right key here: rows are only added or removed at the end.
            <tr key={rowIndex}>
              <td>{rowIndex + 1}</td>
              <td>
                <input
                  type="text"
                  aria-label={'Serial number of unit ' + (rowIndex + 1)}
                  value={unit.serialNumber}
                  placeholder="Enter unique serial #"
                  className={getSerialInputClass(unit)}
                  onChange={(event) => onUnitChange(rowIndex, 'serialNumber', event.target.value)}
                />
              </td>
              <td>
                <select
                  aria-label={'Condition of unit ' + (rowIndex + 1)}
                  value={unit.condition}
                  onChange={(event) => onUnitChange(rowIndex, 'condition', event.target.value)}
                >
                  {REGISTRATION_CONDITION_OPTIONS.map((condition) => (
                    <option key={condition} value={condition}>{getStatusLabel(condition)}</option>
                  ))}
                </select>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export default UnitSerialTable;
