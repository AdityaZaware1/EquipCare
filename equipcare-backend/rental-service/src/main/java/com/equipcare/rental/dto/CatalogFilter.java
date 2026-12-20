package com.equipcare.rental.dto;

import com.equipcare.rental.enums.RentalCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Optional query values of GET /api/rental/catalog (?category=&hospitalId=&bookableOnly=&search=). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CatalogFilter {

    private RentalCategory category;
    private String hospitalId;
    private Boolean bookableOnly;
    private String search;
}
