package example.logistics;

public final class ShipmentDeskServiceTest {
    public static void main(String[] args) {
        ShipmentDeskService service = new ShipmentDeskService();
        ShipmentDeskService.Shipment delivered = ShipmentDeskService.sample();
        check(service.decide(delivered) == ShipmentDeskService.Decision.DELIVERED, "proof of delivery decides delivered");
        check(service.decide(new ShipmentDeskService.Shipment("t", "s", java.util.List.of(), "", true)) == ShipmentDeskService.Decision.EXCEPTION_REVIEW, "damage decides review");
        System.out.println("ShipmentDeskServiceTest passed");
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
