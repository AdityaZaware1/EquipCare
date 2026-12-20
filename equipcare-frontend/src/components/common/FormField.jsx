/**
 * One form field: label on top, the input in the middle, a red error under it.
 * The input itself is written by the page, between <FormField> and </FormField>.
 *
 * Usage:
 *   <FormField label="Hospital Name" htmlFor="hospital-name" required error={formErrors.hospitalName}>
 *     <input id="hospital-name" type="text" ... className={getInputClass(formErrors.hospitalName)} />
 *   </FormField>
 *
 * Props:
 *   label    -> text of the label
 *   htmlFor  -> id of the input (clicking the label then focuses the input)
 *   required -> true = adds a "*" after the label
 *   hint     -> optional small grey text after the label, for example "(min 6 chars)"
 *   helpText -> optional small grey rule under the input (hidden while an error is shown)
 *   error    -> error message to show under the input ('' = no error)
 *   children -> the input / select / textarea
 */
function FormField({ label, htmlFor, required = false, hint, helpText, error, children }) {
  return (
    <div className="form-group">
      <label htmlFor={htmlFor}>
        {label}
        {required && ' *'}
        {hint && <span className="hint-inline"> {hint}</span>}
      </label>
      {children}
      {helpText && !error && <div className="field-help">{helpText}</div>}
      {error && <div className="field-error">{error}</div>}
    </div>
  );
}

export default FormField;
