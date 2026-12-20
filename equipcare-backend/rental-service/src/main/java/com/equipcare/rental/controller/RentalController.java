package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.RentalResponse;
import com.equipcare.rental.enums.RentalStatus;
import com.equipcare.rental.service.RentalQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Rentals (approved requests): list and details. Delivery, extensions and returns have their own controllers. */
@RestController
@RequestMapping("/api/rental/rentals")
@PreAuthorize(RoleConstants.IS_RENTAL_VIEWER)
public class RentalController {

    private final RentalQueryService rentalQueryService;

    public RentalController(RentalQueryService rentalQueryService) {
        this.rentalQueryService = rentalQueryService;
    }

    @GetMapping
    public List<RentalResponse> listRentals(@RequestParam(required = false) RentalStatus status) {
        return rentalQueryService.listRentals(status);
    }

    @GetMapping("/{rentalId}")
    public RentalResponse getRental(@PathVariable String rentalId) {
        return rentalQueryService.getRental(rentalId);
    }
}
