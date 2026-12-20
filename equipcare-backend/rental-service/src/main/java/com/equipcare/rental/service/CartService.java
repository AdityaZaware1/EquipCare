package com.equipcare.rental.service;

import com.equipcare.common.exception.BusinessException;
import com.equipcare.rental.constants.RentalConstants;
import com.equipcare.rental.dto.CatalogItemResponse;
import com.equipcare.rental.entity.CartItem;
import com.equipcare.rental.entity.CatalogItem;
import com.equipcare.rental.repository.CartItemRepository;
import com.equipcare.rental.repository.CatalogItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The External Renter's own cart. The user id always comes from the token, so nobody can touch another cart.
 * Items stay in the cart even when they become unbookable (the card then shows why).
 */
@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final CatalogItemRepository catalogItemRepository;
    private final CatalogResponseAssembler responseAssembler;
    private final CatalogQueryService catalogQueryService;
    private final RentalAccessGuard accessGuard;
    private final Clock clock;

    public CartService(CartItemRepository cartItemRepository,
                       CatalogItemRepository catalogItemRepository,
                       CatalogResponseAssembler responseAssembler,
                       CatalogQueryService catalogQueryService,
                       RentalAccessGuard accessGuard,
                       Clock clock) {
        this.cartItemRepository = cartItemRepository;
        this.catalogItemRepository = catalogItemRepository;
        this.responseAssembler = responseAssembler;
        this.catalogQueryService = catalogQueryService;
        this.accessGuard = accessGuard;
        this.clock = clock;
    }

    /** The cart, oldest item first. */
    @Transactional(readOnly = true)
    public List<CatalogItemResponse> getMyCart() {
        List<String> catalogItemIds = new ArrayList<>();
        for (CartItem cartItem : cartItemRepository.findByUserIdOrderByAddedAtAscCartItemIdAsc(accessGuard.currentUserId())) {
            catalogItemIds.add(cartItem.getCatalogItemId());
        }
        List<CatalogItem> items = new ArrayList<>();
        for (String catalogItemId : catalogItemIds) {
            catalogItemRepository.findById(catalogItemId).ifPresent(items::add);
        }
        return responseAssembler.toResponses(items);
    }

    /** 404 for an unknown or hidden item, 400 when not published or already in the cart. */
    @Transactional
    public CatalogItemResponse addToCart(String catalogItemId) {
        CatalogItem item = catalogQueryService.findVisibleItem(catalogItemId);
        if (!item.isPublished()) {
            throw new BusinessException(RentalConstants.ONLY_PUBLISHED_IN_CART_MESSAGE);
        }
        String userId = accessGuard.currentUserId();
        if (cartItemRepository.existsByUserIdAndCatalogItemId(userId, catalogItemId)) {
            throw new BusinessException(RentalConstants.ALREADY_IN_CART_MESSAGE);
        }

        CartItem cartItem = new CartItem();
        cartItem.setUserId(userId);
        cartItem.setCatalogItemId(catalogItemId);
        cartItem.setAddedAt(LocalDateTime.now(clock));
        cartItemRepository.save(cartItem);
        return responseAssembler.toResponse(item);
    }

    /** Removing an item that is not in the cart is not an error (the result is the same). */
    @Transactional
    public void removeFromCart(String catalogItemId) {
        cartItemRepository.deleteByUserIdAndCatalogItemId(accessGuard.currentUserId(), catalogItemId);
    }
}
