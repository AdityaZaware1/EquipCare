package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.entity.CatalogItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Date and cost rules of a rental request.
 *
 * Duration is INCLUSIVE: start 22 Dec and end 26 Dec = 5 days (the renter has the device on all five days).
 * The prototype used a rounded difference (end - start, at least 1), which charged one day too little;
 * we chose the inclusive count because it is what a renter expects to pay for.
 */
@Component
public class RentalPeriodCalculator {

    private final Clock clock;
    private final int maxRentalDays;

    public RentalPeriodCalculator(Clock clock, @Value("${app.rental.max-days}") int maxRentalDays) {
        this.clock = clock;
        this.maxRentalDays = maxRentalDays;
    }

    /** Checks the dates against the item's minimum and the configured maximum; returns the number of days. */
    public int validateAndCountDays(CatalogItem item, LocalDate startDate, LocalDate endDate) {
        if (startDate.isBefore(LocalDate.now(clock))) {
            throw new BusinessException(RentalConstants.START_DATE_IN_PAST_MESSAGE);
        }
        if (endDate.isBefore(startDate)) {
            throw new BusinessException(RentalConstants.END_BEFORE_START_MESSAGE);
        }
        int durationDays = (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (durationDays < item.getMinRentalDays()) {
            throw new BusinessException(String.format(RentalConstants.MIN_DAYS_MESSAGE, item.getMinRentalDays()));
        }
        if (durationDays > maxRentalDays) {
            throw new BusinessException(String.format(RentalConstants.MAX_DAYS_MESSAGE, maxRentalDays));
        }
        return durationDays;
    }

    /** Cost = days x daily rate (BigDecimal: no rounding errors with money). The deposit is separate. */
    public BigDecimal calculateRentalCost(BigDecimal dailyRate, int durationDays) {
        return dailyRate.multiply(BigDecimal.valueOf(durationDays));
    }
}
