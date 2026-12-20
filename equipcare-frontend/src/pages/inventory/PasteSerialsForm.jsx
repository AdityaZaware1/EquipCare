import { useState } from 'react';
import FormField from '../../components/common/FormField';
import { MAX_BATCH_SIZE } from '../../constants/inventory';
import { parseSerialList } from './addEquipmentHelpers';

const TEXTAREA_ROWS = 6;

/**
 * "Paste a list" of serial numbers (inside a Modal on the Add Equipment page).
 * Serial numbers can be separated by new lines, commas or semicolons.
 *
 * Props:
 *   onApply  -> called with the list of serial numbers
 *   onCancel -> called when the user clicks Cancel
 */
function PasteSerialsForm({ onApply, onCancel }) {
  const [pastedText, setPastedText] = useState('');
  const [errorText, setErrorText] = useState('');

  function handleTextChange(event) {
    setPastedText(event.target.value);
    setErrorText('');
  }

  function handleSubmit(event) {
    event.preventDefault();
    const serialList = parseSerialList(pastedText);
    if (serialList.length === 0) {
      setErrorText('No serial numbers found.');
      return;
    }
    if (serialList.length > MAX_BATCH_SIZE) {
      setErrorText('At most ' + MAX_BATCH_SIZE + ' serial numbers can be registered at once (you pasted ' + serialList.length + ').');
      return;
    }
    onApply(serialList);
  }

  return (
    <form className="form-stack" noValidate onSubmit={handleSubmit}>
      <FormField label="Serial Numbers" htmlFor="paste-serials" hint="(one per line, or separated by commas)" error={errorText}>
        <textarea id="paste-serials" rows={TEXTAREA_ROWS} value={pastedText} onChange={handleTextChange}
          placeholder="SN-VNT-101, SN-VNT-102, SN-VNT-103" />
      </FormField>
      <p className="small-text muted-text">The quantity is set to the number of serial numbers you paste.</p>
      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel}>Cancel</button>
        <button type="submit" className="btn btn-primary">Apply Serial Numbers</button>
      </div>
    </form>
  );
}

export default PasteSerialsForm;
