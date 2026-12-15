package mt.edu.um.onlineorders.inventory;

/**
 * Wynik proby rezerwacji. W wersji event-driven odpowiadaly mu dwa osobne zdarzenia:
 * InventoryReservedEvent (reserved = true) albo InventoryRejectedEvent (reserved = false).
 */
public record ReservationResult(boolean reserved, int onHand, String reason) {
}
