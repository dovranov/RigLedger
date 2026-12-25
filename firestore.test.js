const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trucker_1";
const BOB_UID = "bob_trucker_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- UNAUTHENTICATED & CROSS-USER ISOLATION ---

test("Unauthenticated user cannot read or write trucks, expenses, or recurring bills", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/trucks`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/recurring_bills`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_1").set({
      userId: ALICE_UID,
      name: "Unit 104",
      odometerMiles: 250000,
      monthlyPaymentCents: 245000,
      monthlyInsuranceCents: 98000,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's fleet data", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection(`users/${ALICE_UID}/trucks`).doc("truck_1").set({
      userId: ALICE_UID,
      name: "Freightliner Cascadia",
      odometerMiles: 312000,
      monthlyPaymentCents: 240000,
      monthlyInsuranceCents: 95000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      userId: ALICE_UID,
      truckId: "truck_1",
      truckName: "Freightliner Cascadia",
      category: "FUEL",
      title: "Pilot Diesel Fill-up",
      amountCents: 48500,
      expenseDateMillis: Date.now() - 86400000,
      paymentMethod: "FUEL_CARD",
      recurring: false,
      taxDeductible: true,
      gallons: 125.4,
      odometerMiles: 312000,
      stateCode: "TX",
      createdAt: created,
      updatedAt: created,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/trucks`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_1").update({
      odometerMiles: 999999,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").delete());
});

// --- TRUCKS CRUD & SECURITY BOUNDS ---

test("Owner can create, list, partially update, and delete a truck; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Valid Kotlin-mirrored create payload (no `id` field, optional fields present)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").set({
      userId: ALICE_UID,
      name: "Unit #104 Cascadia",
      make: "Freightliner",
      model: "Cascadia 126",
      year: 2022,
      unitNumber: "#104",
      plateNumber: "TX-8842K",
      odometerMiles: 285400,
      monthlyPaymentCents: 245000,
      monthlyInsuranceCents: 112000,
      fuelTankGallons: 200.0,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository observeTrucks()
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/trucks`).get());

  // Partial odometer update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").update({
      odometerMiles: 286120,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject Ghost Field / Shadow Update
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject `@DocumentId` `id` field injected in payload
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_bad_id").set({
      id: "truck_bad_id",
      userId: ALICE_UID,
      name: "Bad Truck",
      odometerMiles: 0,
      monthlyPaymentCents: 0,
      monthlyInsuranceCents: 0,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_future").set({
      userId: ALICE_UID,
      name: "Future Truck",
      odometerMiles: 0,
      monthlyPaymentCents: 0,
      monthlyInsuranceCents: 0,
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").delete());
});

// --- EXPENSES CRUD, RELATIONAL INTEGRITY & QUERIES ---

test("Owner can create and update expenses linked to existing truck or FLEET_GENERAL; orphan truckId fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Create truck first
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_104").set({
      userId: ALICE_UID,
      name: "Unit #104",
      odometerMiles: 120000,
      monthlyPaymentCents: 220000,
      monthlyInsuranceCents: 90000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid Fuel expense linked to truck_104
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").set({
      userId: ALICE_UID,
      truckId: "truck_104",
      truckName: "Unit #104",
      category: "FUEL",
      title: "Love's Diesel Stop",
      amountCents: 51240,
      expenseDateMillis: Date.now() - 3600000,
      vendor: "Love's #412",
      notes: "132 gal ultra low sulfur diesel + DEF",
      paymentMethod: "FUEL_CARD",
      recurring: false,
      taxDeductible: true,
      gallons: 132.0,
      odometerMiles: 120450,
      stateCode: "OH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid FLEET_GENERAL expense (e.g. dispatch software)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_eld_1").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "DISPATCH_SOFTWARE",
      title: "ELD Monthly Subscription",
      amountCents: 4500,
      expenseDateMillis: Date.now() - 7200000,
      paymentMethod: "CREDIT_CARD",
      recurring: true,
      taxDeductible: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject orphan truckId that does not exist
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_orphan").set({
      userId: ALICE_UID,
      truckId: "nonexistent_truck",
      truckName: "Ghost Rig",
      category: "REPAIRS",
      title: "Brake Chamber",
      amountCents: 35000,
      expenseDateMillis: Date.now() - 3600000,
      paymentMethod: "CREDIT_CARD",
      recurring: false,
      taxDeductible: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_bad_cat").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "INVALID_CAT",
      title: "Bad Category",
      amountCents: 1000,
      expenseDateMillis: Date.now() - 3600000,
      paymentMethod: "CASH",
      recurring: false,
      taxDeductible: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject zero/negative amount
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_zero").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "TOLLS_SCALES",
      title: "Free Toll",
      amountCents: 0,
      expenseDateMillis: Date.now() - 3600000,
      paymentMethod: "CASH",
      recurring: false,
      taxDeductible: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on expense
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      title: "Love's Diesel + DEF",
      amountCents: 53000,
      updatedAt: pastDate(1000),
    })
  );

  // Partial update: attach receipt photo directly to a specific expense entry
  const sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==";
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      receiptPhotoBase64: sampleBase64,
      updatedAt: pastDate(800),
    })
  );

  // Create expense with receiptPhotoBase64 included
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_with_receipt").set({
      userId: ALICE_UID,
      truckId: "truck_104",
      truckName: "Unit #104",
      category: "REPAIRS",
      title: "TA Truck Service Receipt",
      amountCents: 42500,
      expenseDateMillis: Date.now() - 1800000,
      paymentMethod: "CREDIT_CARD",
      recurring: false,
      taxDeductible: true,
      receiptPhotoBase64: sampleBase64,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized receiptPhotoBase64 (> 450,000 chars)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      receiptPhotoBase64: "A".repeat(450001),
      updatedAt: pastDate(600),
    })
  );

  // Cross-user cannot attach receipt photo to Alice's expense
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      receiptPhotoBase64: sampleBase64,
      updatedAt: pastDate(500),
    })
  );

  // Query matching Kotlin repository observeExpenses()
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/expenses`)
      .orderBy("expenseDateMillis", "desc")
      .get()
  );
});

// --- RECURRING BILLS CRUD & MARK PAID ---

test("Owner can create, list, mark paid, and update recurring monthly bills", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_bills`).doc("bill_1").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      title: "Commercial Truck Insurance",
      category: "INSURANCE",
      amountCents: 118500,
      dueDayOfMonth: 15,
      frequency: "MONTHLY",
      vendor: "Progressive Commercial",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mark paid for 2026-12
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_bills`).doc("bill_1").update({
      lastPaidMonthKey: "2026-12",
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid dueDayOfMonth > 31
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/recurring_bills`).doc("bill_1").update({
      dueDayOfMonth: 45,
      updatedAt: pastDate(500),
    })
  );

  // List query matching Kotlin repository observeRecurringBills()
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_bills`).get()
  );
});

// --- EARNINGS CRUD, RELATIONAL INTEGRITY, ISOLATION & QUERIES ---

test("Unauthenticated and cross-user access to earnings is strictly denied", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection(`users/${ALICE_UID}/earnings`)
      .doc("earn_1")
      .set({
        userId: ALICE_UID,
        truckId: "FLEET_GENERAL",
        truckName: "All Fleet",
        category: "FREIGHT_LOAD",
        title: "Dallas TX to Atlanta GA",
        amountCents: 285000,
        earningDateMillis: Date.now() - 86400000,
        brokerOrClient: "C.H. Robinson",
        loadNumber: "LD-4491",
        originState: "TX",
        destinationState: "GA",
        loadedMiles: 785,
        status: "PAID",
        createdAt: created,
        updatedAt: created,
      });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/earnings`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_1").get()
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/earnings`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_1").get()
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_1").update({
      status: "PENDING",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_1").delete()
  );
});

test("Owner can create, list, mark paid, update, and delete earnings; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Create truck first
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_205").set({
      userId: ALICE_UID,
      name: "Unit #205 Kenworth",
      odometerMiles: 195000,
      monthlyPaymentCents: 250000,
      monthlyInsuranceCents: 105000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid freight load earning linked to truck_205
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").set({
      userId: ALICE_UID,
      truckId: "truck_205",
      truckName: "Unit #205 Kenworth",
      category: "FREIGHT_LOAD",
      title: "Chicago IL -> Nashville TN",
      amountCents: 195000,
      earningDateMillis: Date.now() - 3600000,
      brokerOrClient: "TQL Logistics",
      loadNumber: "PRO-78211",
      originState: "IL",
      destinationState: "TN",
      loadedMiles: 472,
      driverSharePercent: 80.0,
      status: "PENDING",
      notes: "POD uploaded via broker portal",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid FLEET_GENERAL earning (minimal required fields only, optional omitted)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_fsc_1").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "FUEL_SURCHARGE",
      title: "Weekly FSC Settlement",
      amountCents: 42000,
      earningDateMillis: Date.now() - 7200000,
      status: "PAID",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Quick partial update: mark pending load as PAID
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").update({
      status: "PAID",
      updatedAt: pastDate(1000),
    })
  );

  // Reject orphan truckId
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_orphan").set({
      userId: ALICE_UID,
      truckId: "missing_truck",
      truckName: "Missing Rig",
      category: "FREIGHT_LOAD",
      title: "Orphan Load",
      amountCents: 150000,
      earningDateMillis: Date.now() - 3600000,
      status: "PAID",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid earning category
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_bad_cat").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "LOTTERY",
      title: "Bad Category",
      amountCents: 50000,
      earningDateMillis: Date.now() - 3600000,
      status: "PAID",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid settlement status
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(500),
    })
  );

  // Reject zero amount
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_zero").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "DETENTION_LAYOVER",
      title: "Zero Detention",
      amountCents: 0,
      earningDateMillis: Date.now() - 3600000,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range driverSharePercent (> 100)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").update({
      driverSharePercent: 125.0,
      updatedAt: pastDate(400),
    })
  );

  // Reject ghost field / immutable createdAt edit
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Query matching Kotlin repository observeEarnings()
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/earnings`)
      .orderBy("earningDateMillis", "desc")
      .get()
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/earnings`).doc("earn_load_1").delete()
  );
});

// --- PREVENTIVE MAINTENANCE & DOT COMPLIANCE ---

test("Unauthenticated and cross-user access to maintenance_items is strictly denied", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection(`users/${ALICE_UID}/maintenance_items`)
      .doc("pm_oil_1")
      .set({
        userId: ALICE_UID,
        truckId: "FLEET_GENERAL",
        truckName: "All Fleet",
        title: "Engine Oil & Filter PM",
        kind: "PM_SERVICE",
        trackingMode: "MILEAGE",
        expenseCategory: "MAINTENANCE",
        intervalMiles: 15000,
        lastServiceOdometer: 300000,
        nextDueOdometer: 315000,
        active: true,
        createdAt: created,
        updatedAt: created,
      });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/maintenance_items`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_1").get()
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/maintenance_items`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_1").get()
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_1").update({
      active: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_1").delete()
  );
});

test("Owner can create, list, log completed, update, and delete maintenance_items; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Create truck first
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_301").set({
      userId: ALICE_UID,
      name: "Unit #301 Peterbilt",
      odometerMiles: 410000,
      monthlyPaymentCents: 260000,
      monthlyInsuranceCents: 110000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid mileage-based PM item linked to truck_301
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").set({
      userId: ALICE_UID,
      truckId: "truck_301",
      truckName: "Unit #301 Peterbilt",
      title: "Engine Oil & Filter PM",
      kind: "PM_SERVICE",
      trackingMode: "MILEAGE",
      expenseCategory: "MAINTENANCE",
      intervalMiles: 15000,
      lastServiceOdometer: 400000,
      nextDueOdometer: 415000,
      estimatedCostCents: 45000,
      vendor: "Speedco Truck Lube",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid date-based DOT compliance item
  const nowMs = Date.now();
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("dot_annual_301").set({
      userId: ALICE_UID,
      truckId: "truck_301",
      truckName: "Unit #301 Peterbilt",
      title: "Annual DOT Inspection",
      kind: "DOT_COMPLIANCE",
      trackingMode: "DATE",
      expenseCategory: "MAINTENANCE",
      intervalMonths: 12,
      lastServiceDateMillis: nowMs - 86400000 * 300,
      nextDueDateMillis: nowMs + 86400000 * 65,
      estimatedCostCents: 12500,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Action: log service completed (partial update)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").update({
      lastServiceOdometer: 415200,
      nextDueOdometer: 430200,
      lastServiceDateMillis: nowMs,
      vendor: "TA Truck Service",
      updatedAt: pastDate(1000),
    })
  );

  // Reject orphan truckId
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_orphan").set({
      userId: ALICE_UID,
      truckId: "nonexistent_rig",
      truckName: "Ghost Rig",
      title: "Brake Inspection",
      kind: "TIRES_BRAKES",
      trackingMode: "MILEAGE",
      expenseCategory: "TIRES",
      intervalMiles: 25000,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid kind
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_bad_kind").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      title: "Invalid Kind",
      kind: "MAGIC_CHECK",
      trackingMode: "DATE",
      expenseCategory: "MAINTENANCE",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range intervalMiles (< 100)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").update({
      intervalMiles: 50,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // List query matching Kotlin repository observeMaintenanceItems()
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).get()
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").delete()
  );
});


