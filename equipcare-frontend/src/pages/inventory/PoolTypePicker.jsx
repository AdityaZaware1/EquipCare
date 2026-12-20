import { POOL_TYPE_CARDS } from '../../constants/inventory';

/**
 * Three clickable cards to choose the pool of new equipment (Add Equipment page, section C).
 * Each card is a hidden radio button with a title and a short explanation.
 *
 * Props:
 *   selectedPoolType -> the chosen pool, for example 'INTERNAL_SHARING'
 *   onChange         -> called with the new pool type
 */
function PoolTypePicker({ selectedPoolType, onChange }) {
  return (
    <div className="add-equipment-pool-grid" role="radiogroup">
      {POOL_TYPE_CARDS.map((poolCard) => {
        const isSelected = poolCard.value === selectedPoolType;
        let cardClassName = 'add-equipment-pool-option';
        if (isSelected) {
          cardClassName = cardClassName + ' selected';
        }
        return (
          <label key={poolCard.value} className={cardClassName}>
            <input
              type="radio"
              name="poolType"
              value={poolCard.value}
              checked={isSelected}
              onChange={() => onChange(poolCard.value)}
              className="add-equipment-pool-radio"
            />
            <strong>{poolCard.title}</strong>
            <span className="small-text muted-text">{poolCard.description}</span>
          </label>
        );
      })}
    </div>
  );
}

export default PoolTypePicker;
