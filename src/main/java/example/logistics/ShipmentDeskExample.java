package example.logistics;

public final class ShipmentDeskExample {
    public static void main(String[] args) throws Exception {
        String apiKey = System.getenv("INFRAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY before running");
        String email = System.getenv("INFRAI_TEST_EMAIL");
        if (email == null || email.isBlank()) throw new IllegalStateException("Set INFRAI_TEST_EMAIL before running");
        ShipmentDeskService desk = new ShipmentDeskService();
        ShipmentDeskService.Shipment shipment = ShipmentDeskService.sample();
        InfraiAccountClient client = new InfraiAccountClient(apiKey);
        String userId = null;
        String tenantKeyId = null;
        String temporaryId = null;
        String replacementKeyId = null;
        try {
            ShipmentDeskService.TenantSetup setup = desk.provision(client, shipment.tenant(), email, shipment);
            userId = client.keyId(setup.userResponse());
            tenantKeyId = client.keyId(setup.keyResponse());
            System.out.println("shipment=" + shipment.shipmentId() + " decision=" + setup.shipmentDecision());
            String temporary = client.createKey("rotation lesson temporary", "temporary-" + shipment.shipmentId());
            temporaryId = client.keyId(temporary);
            String replacement = client.rotateKey(temporaryId, 2, "rotate-" + shipment.shipmentId());
            replacementKeyId = client.keyId(replacement);
            client.revokeKey(replacementKeyId);
            replacementKeyId = null;
            client.revokeKey(temporaryId);
            temporaryId = null;
            System.out.println("temporary key lifecycle completed: created, rotated, revoked");
        } finally {
            if (replacementKeyId != null) client.revokeKey(replacementKeyId);
            if (temporaryId != null) client.revokeKey(temporaryId);
            if (tenantKeyId != null) client.revokeKey(tenantKeyId);
            if (userId != null) client.deleteUser(userId);
        }
    }
}
