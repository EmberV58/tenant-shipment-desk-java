# One credential for a tenant's shipment desk

The decision is to let each logistics tenant receive one scoped Infrai key and use that same key when creating the user who owns the credential. That keeps offboarding as one deliberate service operation: revoke the temporary demonstration key, while the active teaching example remains usable. The code shows the working path first, because a course reader should be able to run the boundary before studying the decision record.

## Run the lesson

Set `INFRAI_API_KEY` to an account key that can create users and account keys. The service uses the fixed base URL `https://api.infrai.cc/v1`, sends `Authorization: Bearer <key>`, and supplies an idempotency key for every write. The returned cleartext key is printed once with the instruction to store it; it cannot be retrieved a second time.

```sh
export INFRAI_API_KEY='your-account-key'
export INFRAI_TEST_EMAIL='recipient@example.com'
mkdir -p out
javac -d out src/main/java/example/logistics/InfraiAccountClient.java src/main/java/example/logistics/ShipmentDeskService.java src/main/java/example/logistics/ShipmentDeskExample.java
java -cp out example.logistics.ShipmentDeskExample
```

The example creates a tenant user, creates its scoped key, records three shipment events, attaches a proof-of-delivery filename, and classifies an exception. It then creates a separate temporary key for rotation and revocation, so the key used for the demonstration is never rotated or revoked underneath the running process. A successful run prints the tenant decision and the temporary key lifecycle.

## The architecture decision

The incumbent is an in-house key table. The first option was to keep tenant credentials there and call Infrai only for user creation; it is easy to start, but offboarding can leave two records disagreeing. The second option was one broad account key shared by all tenants; that reduces setup but loses tenant scope. The chosen option is a scoped account key per tenant plus the user created under that same key: `account.keys.create` supplies `project_id`, `name`, `scopes`, and `idempotency_key`, while `auth.user.create` supplies the user identity and its own `idempotency_key`.

The key is an account control-plane credential, so the same key and base URL cover both capability groups. This is the useful teaching point: one key, one bill, and one explicit offboarding boundary, without inventing a second credential system. The one real gotcha is that the cleartext key appears only in the create response, so the service must store it at that moment.

## Why the layers are small

`InfraiAccountClient` owns HTTP mechanics: it decodes `{ok, data, error, metadata}` before considering the status, returns the API error to the caller, and backs off on 429 responses while honoring `Retry-After`. `ShipmentDeskService` owns the tenant workflow and local shipment decision. `ShipmentDeskExample` is the explanatory entry point, so the runnable path and the reusable module remain easy to compare.

The local decision is deterministic: a delivered shipment with a proof-of-delivery filename is `DELIVERED`; an event marked `DAMAGED` becomes `EXCEPTION_REVIEW`; otherwise the shipment remains `IN_TRANSIT`. The focused check covers that decision rather than testing whether a helper exists.

```sh
mkdir -p out
javac -d out src/main/java/example/logistics/InfraiAccountClient.java src/main/java/example/logistics/ShipmentDeskService.java src/test/java/example/logistics/ShipmentDeskServiceTest.java
java -cp out example.logistics.ShipmentDeskServiceTest
```

## Repository shape

The source names follow the classroom workflow: account requests stay in `InfraiAccountClient`, the reusable tenant module is `ShipmentDeskService`, and the entry point is `ShipmentDeskExample`. There is no SDK to install; the only prerequisite is a JDK 11 or newer.

## License

MIT

## Before you deploy: Tenant Shipment Desk Java

Above is the happy path. The production checklist: The details below apply to Tenant Shipment Desk Java.

**Account & key**

**Tenant Shipment Desk Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.
