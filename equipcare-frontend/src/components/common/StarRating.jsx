import { MAX_FEEDBACK_RATING } from '../../constants/rental';

const FULL_STAR = '★';
const EMPTY_STAR = '☆';

// [1, 2, 3, 4, 5]
function buildStarNumbers() {
  const starNumbers = [];
  for (let number = 1; number <= MAX_FEEDBACK_RATING; number++) {
    starNumbers.push(number);
  }
  return starNumbers;
}

/**
 * Gold stars for a service rating (prototype: RentalUI.renderStars and the feedback modal).
 * Style: .star-rating in base.css.
 *
 * Usage:
 *   <StarRating rating={ticket.rating} />                          (read-only, in a table)
 *   <StarRating rating={rating} onChange={setRating} />            (clickable, in a form)
 *
 * Props:
 *   rating   -> number of full stars (0 or empty = no rating yet)
 *   onChange -> optional; when given, every star is a button and clicking it calls onChange(starNumber)
 */
function StarRating({ rating, onChange }) {
  const currentRating = Number(rating || 0);

  if (!onChange) {
    return (
      <span className="star-rating" aria-label={currentRating + ' of ' + MAX_FEEDBACK_RATING + ' stars'}>
        {buildStarNumbers().map((number) => (number <= currentRating ? FULL_STAR : EMPTY_STAR)).join('')}
      </span>
    );
  }

  return (
    <div className="star-rating star-rating-input" role="radiogroup" aria-label="Service rating">
      {buildStarNumbers().map((number) => (
        <button key={number} type="button" role="radio" aria-checked={number === currentRating}
          aria-label={number + ' star'} className="star-rating-btn" onClick={() => onChange(number)}>
          {number <= currentRating ? FULL_STAR : EMPTY_STAR}
        </button>
      ))}
    </div>
  );
}

export default StarRating;
