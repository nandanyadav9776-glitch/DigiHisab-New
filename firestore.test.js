const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_shop_123";
const BOB_UID = "bob_shop_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Ramesh",
      phone: "9876543210",
      address: "Main Road",
      openingBalancePaise: 0,
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's shop data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Suresh",
      phone: "9876500001",
      address: "Bazar",
      openingBalancePaise: 0,
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").delete());
});

test("ShopProfile: valid create, partial update, reject ghost field and future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("shopProfiles").doc("default");

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      shopName: "NANDAN DIGITAL SEVA KENDRA",
      address: "Station Road",
      phone: "9876543210",
      receiptHeader: "Welcome",
      receiptFooter: "Thank You",
      defaultReceiptLayout: "STANDARD",
      language: "hi",
      currencySymbol: "₹",
      nextReceiptSeq: 1,
      updatedAtMs: 1700000000000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    ref.update({
      shopName: "NANDAN SEVA KENDRA",
      updatedAtMs: 1700000005000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("shopProfiles").doc("ghost").set({
      userId: ALICE_UID,
      shopName: "Test",
      address: "",
      phone: "",
      defaultReceiptLayout: "STANDARD",
      language: "hi",
      currencySymbol: "₹",
      nextReceiptSeq: 1,
      updatedAtMs: 1000,
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("shopProfiles").doc("future").set({
      userId: ALICE_UID,
      shopName: "Future",
      address: "",
      phone: "",
      defaultReceiptLayout: "STANDARD",
      language: "hi",
      currencySymbol: "₹",
      nextReceiptSeq: 1,
      updatedAtMs: 1000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Customers, Services, Receipts, Transactions, UdharEntries & UdharPayments CRUD and list queries succeed for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userDoc.collection("customers").doc("c_1").set({
      userId: ALICE_UID,
      name: "Amit Kumar",
      phone: "9988776655",
      address: "Ward 4",
      openingBalancePaise: 0,
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("customers").get());

  await assertSucceeds(
    userDoc.collection("services").doc("s_1").set({
      userId: ALICE_UID,
      name: "PAN Card Apply",
      category: "CSC",
      defaultPricePaise: 25000,
      unit: "Per Form",
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("services").get());

  await assertSucceeds(
    userDoc.collection("receipts").doc("r_1").set({
      userId: ALICE_UID,
      receiptNumber: "DH-2026-0001",
      dateEpochMs: 1700000000000,
      customerId: "c_1",
      customerName: "Amit Kumar",
      customerPhone: "9988776655",
      items: [{ serviceName: "PAN Card Apply", qty: 1, ratePaise: 25000, totalPaise: 25000 }],
      subtotalPaise: 25000,
      discountPaise: 0,
      grandTotalPaise: 25000,
      paidPaise: 15000,
      duePaise: 10000,
      paymentMethod: "UPI",
      paymentStatus: "PARTIAL",
      layoutType: "STANDARD",
      notes: "Urgent",
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("receipts").get());

  await assertSucceeds(
    userDoc.collection("transactions").doc("t_1").set({
      userId: ALICE_UID,
      type: "RECEIPT_PAYMENT",
      category: "Receipt Collection",
      amountPaise: 15000,
      dateEpochMs: 1700000000000,
      paymentMethod: "UPI",
      description: "Receipt DH-2026-0001",
      customerId: "c_1",
      customerName: "Amit Kumar",
      receiptId: "r_1",
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("transactions").get());

  await assertSucceeds(
    userDoc.collection("udharEntries").doc("u_1").set({
      userId: ALICE_UID,
      direction: "RECEIVABLE",
      partyId: "c_1",
      partyName: "Amit Kumar",
      partyPhone: "9988776655",
      totalAmountPaise: 10000,
      paidAmountPaise: 0,
      remainingPaise: 10000,
      receiptId: "r_1",
      description: "Balance from DH-2026-0001",
      status: "OPEN",
      updatedAtMs: 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("udharEntries").get());

  await assertSucceeds(
    userDoc.collection("udharPayments").doc("up_1").set({
      userId: ALICE_UID,
      udharId: "u_1",
      partyName: "Amit Kumar",
      amountPaise: 10000,
      paymentMethod: "CASH",
      dateEpochMs: 1700000050000,
      note: "Final settlement",
      transactionId: "t_2",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userDoc.collection("udharPayments").get());
});
