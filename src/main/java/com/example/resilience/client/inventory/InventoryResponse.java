package com.example.resilience.client.inventory;

public record InventoryResponse(
    String productId,
    boolean available,
    int stockLevel,
    String warehouseId
) {}
