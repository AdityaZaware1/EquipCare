package com.equipcare.rental.controller;

import com.equipcare.common.constants.RoleConstants;
import com.equipcare.rental.dto.AddToCartRequest;
import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The External Renter's own cart. */
@RestController
@RequestMapping("/api/rental/cart")
@PreAuthorize(RoleConstants.IS_EXTERNAL_RENTER)
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public List<CatalogItemResponse> getMyCart() {
        return cartService.getMyCart();
    }

    /** Answers the catalog item that was added. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogItemResponse addToCart(@Valid @RequestBody AddToCartRequest request) {
        return cartService.addToCart(request.getCatalogItemId());
    }

    @DeleteMapping("/{catalogItemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFromCart(@PathVariable String catalogItemId) {
        cartService.removeFromCart(catalogItemId);
    }
}
