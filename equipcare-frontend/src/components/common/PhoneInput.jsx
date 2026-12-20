import { PHONE_LENGTH, PHONE_PLACEHOLDER } from '../../constants/validationRules';
import { keepDigitsOnly } from '../../utils/formValues';

/**
 * Input for a 10-digit mobile number. Used inside <FormField> by every form with a phone field,
 * so all phone inputs behave the same: numeric keypad on phones, max 10 characters,
 * and only digits are kept while typing (letters, spaces, "+" and "-" are removed).
 *
 * Props:
 *   id, name, value, className, readOnly, disabled -> same as a normal <input>
 *   onValueChange -> called with the digits-only text on every change
 *   onBlur        -> optional, called when the input loses focus (used to show the error early)
 */
function PhoneInput({ id, name, value, className, readOnly = false, disabled = false, onValueChange, onBlur }) {
  function handleChange(event) {
    onValueChange(keepDigitsOnly(event.target.value));
  }

  return (
    <input
      id={id}
      name={name}
      type="tel"
      inputMode="numeric"
      autoComplete="tel-national"
      maxLength={PHONE_LENGTH}
      placeholder={PHONE_PLACEHOLDER}
      value={value}
      className={className}
      readOnly={readOnly}
      disabled={disabled}
      onChange={handleChange}
      onBlur={onBlur}
    />
  );
}

export default PhoneInput;
