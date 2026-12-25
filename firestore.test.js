const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_dickson";
const CUSTOMER_UID = "cust_alice";
const OTHER_UID = "cust_bob";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").where("catalogScope", "==", "DALKASH").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(db.collection("expenses").get());
});

test("Self-registration restricts role to CUSTOMER; prevents self-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = pastDate();

  // Attempting SUPER_ADMIN self-assignment must FAIL
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Alice",
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      preferredLang: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Legitimate CUSTOMER profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Alice",
      email: "alice@example.com",
      role: "CUSTOMER",
      customerCategory: "BUTCHERY",
      region: "Dar es Salaam",
      district: "Ilala",
      preferredLang: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating own role must FAIL
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      role: "BUSINESS_MANAGER",
      updatedAt: pastDate(1000),
    })
  );

  // Updating own language succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      preferredLang: "sw",
      updatedAt: pastDate(1000),
    })
  );
});

test("Email spoofing test: unverified admin email is denied", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "dicksonmutaasa@gmail.com",
    email_verified: false,
  }).firestore();
  const now = pastDate();

  await assertFails(
    spoofDb.collection("products").doc("prod_1").set({
      catalogScope: "DALKASH",
      name: "Beef Sirloin",
      category: "Steak Cuts",
      wholesalePriceTzs: 16500,
      retailPriceTzs: 19000,
      stockKg: 50,
      minStockKg: 10,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified bootstrap admin can manage products, prices, inventory & expenses; customers read catalog only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "dicksonmutaasa@gmail.com",
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertSucceeds(
    adminDb.collection("products").doc("prod_sirloin").set({
      catalogScope: "DALKASH",
      name: "Beef Sirloin",
      nameSw: "Nyama ya Sirloin",
      category: "Steak Cuts",
      description: "Fresh chilled sirloin",
      imageKey: "steak",
      wholesalePriceTzs: 16500,
      retailPriceTzs: 19000,
      stockKg: 100.0,
      minStockKg: 20.0,
      status: "ACTIVE",
      demoFlag: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra `id` field when @DocumentId is used
  await assertFails(
    adminDb.collection("products").doc("prod_bad").set({
      id: "prod_bad",
      catalogScope: "DALKASH",
      name: "Bad Product",
      category: "Beef Cuts",
      wholesalePriceTzs: 10000,
      retailPriceTzs: 12000,
      stockKg: 10,
      minStockKg: 2,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer can query catalog with aligned filter
  await assertSucceeds(
    custDb.collection("products").where("catalogScope", "==", "DALKASH").get()
  );

  // Customer CANNOT create/edit product or read expenses
  await assertFails(
    custDb.collection("products").doc("prod_sirloin").update({
      retailPriceTzs: 100,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(custDb.collection("expenses").get());
});

test("Orders & items isolation + payment verification enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "dicksonmutaasa@gmail.com", email_verified: true }).firestore();
  const now = pastDate();

  // Customer creates own pending unpaid order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      orderNumber: "DKM-20261224-1001",
      userId: CUSTOMER_UID,
      customerName: "Alice Butchery",
      customerPhone: "+255712345678",
      customerCategory: "BUTCHERY",
      fulfillmentType: "DELIVERY",
      region: "Dar es Salaam",
      district: "Kinondoni",
      streetAddress: "Mwenge Road",
      deliveryFeeTzs: 10000,
      subtotalTzs: 95000,
      totalTzs: 105000,
      totalKg: 5.0,
      paidTzs: 0,
      paymentStatus: "UNPAID",
      status: "PENDING",
      priceTier: "RETAIL",
      stockDeducted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Order item subcollection with denormalized userId
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").collection("items").doc("item_1").set({
      orderId: "ord_1",
      userId: CUSTOMER_UID,
      productId: "prod_sirloin",
      productName: "Beef Sirloin",
      quantityKg: 5.0,
      pricePerKgTzs: 19000,
      lineTotalTzs: 95000,
      createdAt: now,
    })
  );

  // Bob cannot read Alice's order or run unfiltered list
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("orders").get());

  // Alice can list own orders
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", CUSTOMER_UID).get());

  // Customer cannot self-confirm a payment!
  await assertFails(
    aliceDb.collection("payments").doc("pay_spoof").set({
      userId: CUSTOMER_UID,
      orderId: "ord_1",
      orderNumber: "DKM-20261224-1001",
      customerName: "Alice Butchery",
      method: "MPESA",
      reference: "FAKE123",
      amountTzs: 105000,
      balanceAfterTzs: 0,
      status: "CONFIRMED",
      recordedByUid: CUSTOMER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer CAN submit payment as PENDING_VERIFICATION
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      userId: CUSTOMER_UID,
      orderId: "ord_1",
      orderNumber: "DKM-20261224-1001",
      customerName: "Alice Butchery",
      method: "MPESA",
      reference: "QWE987654",
      amountTzs: 105000,
      balanceAfterTzs: 0,
      status: "PENDING_VERIFICATION",
      recordedByUid: CUSTOMER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer cannot confirm their own pending payment
  await assertFails(
    aliceDb.collection("payments").doc("pay_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can confirm the payment
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      status: "CONFIRMED",
      confirmedByUid: ADMIN_UID,
      notes: "Verified against M-Pesa statement",
      updatedAt: pastDate(1000),
    })
  );
});

test("Tampered future timestamps are rejected", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "dicksonmutaasa@gmail.com",
    email_verified: true,
  }).firestore();
  const future = new Date(Date.now() + 120000);
  await assertFails(
    adminDb.collection("expenses").doc("exp_future").set({
      category: "FUEL",
      description: "Delivery van diesel",
      amountTzs: 50000,
      recordedByUid: ADMIN_UID,
      createdAt: future,
      updatedAt: future,
    })
  );
});
