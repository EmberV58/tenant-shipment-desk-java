package example.logistics;

import java.util.ArrayList;
import java.util.List;

public final class ShipmentDeskService {
    public enum Decision { IN_TRANSIT, DELIVERED, EXCEPTION_REVIEW }
    public record ShipmentEvent(String code, String detail) {}
    public record Shipment(String tenant, String shipmentId, List<ShipmentEvent> events, String proofOfDelivery, boolean damaged) {}
    public record TenantSetup(String userResponse, String keyResponse, Decision shipmentDecision) {}

    public Decision decide(Shipment shipment) {
        if (shipment.damaged()) return Decision.EXCEPTION_REVIEW;
        if (shipment.proofOfDelivery() != null && !shipment.proofOfDelivery().isBlank()) return Decision.DELIVERED;
        return Decision.IN_TRANSIT;
    }

    public TenantSetup provision(InfraiAccountClient client, String tenant, String email, Shipment shipment) throws Exception {
        String user = client.createUser(email, tenant + " dispatch", "user-" + shipment.shipmentId());
        String key = client.createKey(tenant + " shipment desk", "key-" + shipment.shipmentId());
        return new TenantSetup(user, key, decide(shipment));
    }

    public static Shipment sample() {
        List<ShipmentEvent> events = new ArrayList<>();
        events.add(new ShipmentEvent("PICKED_UP", "Dock 4"));
        events.add(new ShipmentEvent("DELIVERED", "Recipient signed"));
        return new Shipment("riverbend-school", "SHP-1042", events, "pod-SHP-1042.pdf", false);
    }
}
