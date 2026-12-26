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

  // Bounded list query matching Kotlin repository observeTrucks()
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/trucks`).limit(100).get());
  // Unbounded list query is rejected by isBoundedList(500)
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/trucks`).get());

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

  // Valid Fuel expense linked to truck_104 (with Fuel Card / Loyalty program)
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
      fuelCardProgram: "Pilot Flying J",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid update of fuelCardProgram and rejection of > 40 char fuelCardProgram
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      fuelCardProgram: "RTS Fuel Card",
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_fuel_1").update({
      fuelCardProgram: "X".repeat(41),
      updatedAt: pastDate(1500),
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

  // Bounded windowed query matching Kotlin repository observeExpenses()
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/expenses`)
      .orderBy("expenseDateMillis", "desc")
      .limit(100)
      .get()
  );
  // Unbounded or oversized list queries are rejected
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/expenses`)
      .orderBy("expenseDateMillis", "desc")
      .get()
  );
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/expenses`)
      .orderBy("expenseDateMillis", "desc")
      .limit(501)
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

  // Bounded list query matching Kotlin repository observeRecurringBills()
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_bills`).limit(100).get()
  );
  await assertFails(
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

  // Bounded query matching Kotlin repository observeEarnings()
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/earnings`)
      .orderBy("earningDateMillis", "desc")
      .limit(100)
      .get()
  );
  await assertFails(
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

  // Bounded list query matching Kotlin repository observeMaintenanceItems()
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).limit(200).get()
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).get()
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/maintenance_items`).doc("pm_oil_301").delete()
  );
});

// --- PROFIT RESERVES, TAX BUCKETS & WEEKLY GOALS ---

test("Unauthenticated and cross-user access to financial_goals is strictly denied", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection(`users/${ALICE_UID}/financial_goals`)
      .doc("default")
      .set({
        userId: ALICE_UID,
        presetKey: "solo_balanced",
        weeklyProfitGoalCents: 250000,
        monthlyProfitGoalCents: 1000000,
        taxReservePercent: 25.0,
        maintenanceReserveCentsPerMile: 15,
        emergencyReservePercent: 10.0,
        taxGoalCents: 500000,
        maintenanceGoalCents: 1000000,
        emergencyGoalCents: 1000000,
        taxSavedCents: 120000,
        maintenanceSavedCents: 240000,
        emergencySavedCents: 180000,
        createdAt: created,
        updatedAt: created,
      });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/financial_goals`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").get()
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/financial_goals`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").get()
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      taxSavedCents: 0,
      updatedAt: pastDate(1000),
    })
  );
});

test("Owner can create, update targets, deposit into buckets, and invalid financial_goals fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").set({
      userId: ALICE_UID,
      presetKey: "solo_balanced",
      weeklyProfitGoalCents: 250000,
      monthlyProfitGoalCents: 1000000,
      taxReservePercent: 25.0,
      maintenanceReserveCentsPerMile: 15,
      emergencyReservePercent: 10.0,
      taxGoalCents: 500000,
      maintenanceGoalCents: 1000000,
      emergencyGoalCents: 1000000,
      taxSavedCents: 0,
      maintenanceSavedCents: 0,
      emergencySavedCents: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Quick reserve bucket deposit update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      taxSavedCents: 62500,
      maintenanceSavedCents: 45000,
      emergencySavedCents: 25000,
      updatedAt: pastDate(1000),
    })
  );

  // Full preset & target update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      presetKey: "new_truck_shield",
      weeklyProfitGoalCents: 300000,
      monthlyProfitGoalCents: 1200000,
      taxReservePercent: 28.0,
      maintenanceReserveCentsPerMile: 20,
      emergencyReservePercent: 12.0,
      updatedAt: pastDate(500),
    })
  );

  // Reject out-of-range taxReservePercent (> 60)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      taxReservePercent: 75.0,
      updatedAt: pastDate(400),
    })
  );

  // Reject invalid presetKey
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      presetKey: "magic_money",
      updatedAt: pastDate(300),
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Observe/read matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("default").get()
  );

  // Reject non-default goal doc ID and collection list on singleton financial_goals
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).doc("other_goal").set({
      userId: ALICE_UID,
      presetKey: "solo_balanced",
      weeklyProfitGoalCents: 250000,
      monthlyProfitGoalCents: 1000000,
      taxReservePercent: 25.0,
      maintenanceReserveCentsPerMile: 15,
      emergencyReservePercent: 10.0,
      taxGoalCents: 500000,
      maintenanceGoalCents: 1000000,
      emergencyGoalCents: 1000000,
      taxSavedCents: 0,
      maintenanceSavedCents: 0,
      emergencySavedCents: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/financial_goals`).limit(10).get()
  );
});

// --- LAZY EXPENSE RECEIPTS SUBCOLLECTION, BATCH ATOMICITY & HARDENING ---

test("Lazy expense_receipts subcollection enforces owner-only single-doc access, batch creation, and size bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);
  const sampleBase64 = Buffer.from("fake-jpeg-receipt-data").toString("base64");

  // Root user doc itself is locked down
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({ role: "admin" })
  );

  // Orphan receipt without matching expense fails (existsAfter check)
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/expense_receipts`)
      .doc("exp_missing")
      .set({
        userId: ALICE_UID,
        expenseId: "exp_missing",
        photoBase64: sampleBase64,
        updatedAt: created,
      })
  );

  // Atomic WriteBatch creating lightweight Expense (hasReceipt: true) + ExpenseReceipt succeeds
  const batch = aliceDb.batch();
  const expRef = aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_batched_1");
  const receiptRef = aliceDb
    .collection(`users/${ALICE_UID}/expense_receipts`)
    .doc("exp_batched_1");
  batch.set(expRef, {
    userId: ALICE_UID,
    truckId: "FLEET_GENERAL",
    truckName: "All Fleet",
    category: "FUEL",
    title: "Love's Diesel Stop",
    amountCents: 41200,
    expenseDateMillis: Date.now() - 3600000,
    paymentMethod: "FUEL_CARD",
    recurring: false,
    taxDeductible: true,
    hasReceipt: true,
    createdAt: created,
    updatedAt: created,
  });
  batch.set(receiptRef, {
    userId: ALICE_UID,
    expenseId: "exp_batched_1",
    photoBase64: sampleBase64,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Owner can single-doc get receipt, but bulk listing receipts is always denied
  await assertSucceeds(receiptRef.get());
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/expense_receipts`).limit(10).get()
  );

  // Cross-user and unauthenticated access to receipt is strictly denied
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/expense_receipts`).doc("exp_batched_1").get()
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/expense_receipts`).doc("exp_batched_1").delete()
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/expense_receipts`).doc("exp_batched_1").get()
  );

  // Owner can replace receipt via set() with monotonic updatedAt
  const updatedTime = pastDate(2000);
  await assertSucceeds(
    receiptRef.set({
      userId: ALICE_UID,
      expenseId: "exp_batched_1",
      photoBase64: Buffer.from("updated-receipt-jpeg").toString("base64"),
      updatedAt: updatedTime,
    })
  );

  // Timestamp rollback (updatedAt < existing().updatedAt) is rejected
  await assertFails(
    receiptRef.set({
      userId: ALICE_UID,
      expenseId: "exp_batched_1",
      photoBase64: sampleBase64,
      updatedAt: pastDate(9000),
    })
  );

  // Oversized receipt (> 450,000 chars) is rejected
  await assertFails(
    receiptRef.set({
      userId: ALICE_UID,
      expenseId: "exp_batched_1",
      photoBase64: "A".repeat(450001),
      updatedAt: pastDate(500),
    })
  );

  // Atomic batch delete of expense + receipt succeeds
  const delBatch = aliceDb.batch();
  delBatch.delete(expRef);
  delBatch.delete(receiptRef);
  await assertSucceeds(delBatch.commit());
});

// --- DOT COMPLIANCE CAB-CARD DOCUMENT VAULT & LAZY PHOTOS ---

test("Unauthenticated and cross-user access to compliance_docs and compliance_doc_photos is strictly denied", async () => {
  const created = pastDate(10000);
  const sampleBase64 = Buffer.from("fake-cab-card-jpeg").toString("base64");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_cdl_1").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "CDL_LICENSE",
      title: "Commercial Driver's License (CDL)",
      documentNumber: "TX-CDL-994120",
      issuingAuthority: "Texas DPS",
      expirationDateMillis: Date.now() + 86400000 * 180,
      roadsideRequired: true,
      hasPhoto: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_cdl_1").set({
      userId: ALICE_UID,
      docId: "doc_cdl_1",
      photoBase64: sampleBase64,
      updatedAt: created,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/compliance_docs`).limit(50).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_cdl_1").get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_cdl_1").get());

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/compliance_docs`).limit(50).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_cdl_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_cdl_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_cdl_1").update({
      hasPhoto: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_cdl_1").delete());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_cdl_1").delete());
});

test("Owner can batch create, list, attach/replace photo, update, and batch delete compliance_docs; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const sampleBase64 = Buffer.from("fake-irp-cab-card-jpeg").toString("base64");

  // Create truck first
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_701").set({
      userId: ALICE_UID,
      name: "Unit #701 Cascadia",
      odometerMiles: 290000,
      monthlyPaymentCents: 240000,
      monthlyInsuranceCents: 100000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Orphan photo without matching compliance_doc fails (existsAfter)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_orphan").set({
      userId: ALICE_UID,
      docId: "doc_orphan",
      photoBase64: sampleBase64,
      updatedAt: created,
    })
  );

  // Atomic batch create: compliance_doc + compliance_doc_photo succeeds
  const batch = aliceDb.batch();
  const docRef = aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_irp_701");
  const photoRef = aliceDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).doc("doc_irp_701");
  batch.set(docRef, {
    userId: ALICE_UID,
    truckId: "truck_701",
    truckName: "Unit #701 Cascadia",
    category: "CAB_CARD_IRP",
    title: "Cab Card / IRP Registration",
    documentNumber: "IRP-TX-88241",
    issuingAuthority: "Texas DMV",
    issueDateMillis: Date.now() - 86400000 * 60,
    expirationDateMillis: Date.now() + 86400000 * 300,
    roadsideRequired: true,
    hasPhoto: true,
    notes: "Apportioned 48 states",
    createdAt: created,
    updatedAt: created,
  });
  batch.set(photoRef, {
    userId: ALICE_UID,
    docId: "doc_irp_701",
    photoBase64: sampleBase64,
    updatedAt: created,
  });
  await assertSucceeds(batch.commit());

  // Bounded list query succeeds; unbounded or >200 list fails; listing photo subcollection fails
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).limit(200).get());
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).get());
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).limit(201).get());
  await assertSucceeds(photoRef.get());
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/compliance_doc_photos`).limit(10).get());

  // Replace photo with monotonic updatedAt succeeds
  await assertSucceeds(
    photoRef.set({
      userId: ALICE_UID,
      docId: "doc_irp_701",
      photoBase64: Buffer.from("updated-irp-scan").toString("base64"),
      updatedAt: pastDate(2000),
    })
  );

  // Reject oversized photo (>450,000 chars)
  await assertFails(
    photoRef.set({
      userId: ALICE_UID,
      docId: "doc_irp_701",
      photoBase64: "B".repeat(450001),
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_bad_cat").set({
      userId: ALICE_UID,
      truckId: "FLEET_GENERAL",
      truckName: "All Fleet",
      category: "PASSPORT_INVALID",
      title: "Bad Category",
      roadsideRequired: false,
      hasPhoto: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject orphan truckId
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/compliance_docs`).doc("doc_bad_truck").set({
      userId: ALICE_UID,
      truckId: "ghost_truck",
      truckName: "Ghost Truck",
      category: "DOT_INSPECTION",
      title: "Annual DOT",
      roadsideRequired: true,
      hasPhoto: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    docRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Batch truck rename update succeeds
  await assertSucceeds(
    docRef.update({
      truckName: "Unit #701 Freightliner",
      updatedAt: pastDate(500),
    })
  );

  // Atomic batch delete of compliance_doc + photo succeeds
  const delBatch = aliceDb.batch();
  delBatch.delete(docRef);
  delBatch.delete(photoRef);
  await assertSucceeds(delBatch.commit());
});

// --- WEEKLY DRIVER SETTLEMENTS & PAY STUBS ---

test("Unauthenticated and cross-user access to driver_settlements is strictly denied", async () => {
  const created = pastDate(10000);
  const startMs = Date.now() - 86400000 * 7;
  const endMs = Date.now() - 86400000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection(`users/${ALICE_UID}/driver_settlements`)
      .doc("stl_1")
      .set({
        userId: ALICE_UID,
        truckId: "FLEET_GENERAL",
        truckName: "All Fleet",
        driverName: "Carlos Mendez",
        settlementNumber: "STL-20261226-01",
        payPeriodStartMillis: startMs,
        payPeriodEndMillis: endMs,
        payStructure: "PERCENT_OF_GROSS",
        grossRevenueCents: 685000,
        driverPercent: 28.0,
        loadedMiles: 2450,
        ratePerMileCents: 65,
        flatPayCents: 0,
        bonusAccessorialCents: 12500,
        reimbursementCents: 4500,
        fuelAdvanceCents: 15000,
        escrowDeductionCents: 0,
        insuranceDeductionCents: 0,
        otherDeductionCents: 0,
        basePayCents: 191800,
        totalDeductionsCents: 15000,
        netPayCents: 193800,
        status: "DRAFT",
        paymentMethod: "BANK_ACH",
        createdAt: created,
        updatedAt: created,
      });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/driver_settlements`).limit(50).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_1").get());

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/driver_settlements`).limit(50).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_1").update({
      status: "PAID",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_1").delete());
});

test("Owner can create, list (bounded), update status, rename truck, and delete driver_settlements with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const startMs = Date.now() - 86400000 * 7;
  const endMs = Date.now() - 86400000;

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_901").set({
      userId: ALICE_UID,
      name: "Unit #901 Kenworth",
      odometerMiles: 295000,
      monthlyPaymentCents: 220000,
      monthlyInsuranceCents: 95000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  const stlRef = aliceDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_901");
  await assertSucceeds(
    stlRef.set({
      userId: ALICE_UID,
      truckId: "truck_901",
      truckName: "Unit #901 Kenworth",
      driverName: "Marcus Vance",
      settlementNumber: "STL-20261226-01",
      payPeriodStartMillis: startMs,
      payPeriodEndMillis: endMs,
      payStructure: "PERCENT_OF_GROSS",
      grossRevenueCents: 740000,
      driverPercent: 28.5,
      loadedMiles: 2680,
      ratePerMileCents: 65,
      flatPayCents: 0,
      bonusAccessorialCents: 15000,
      reimbursementCents: 6000,
      fuelAdvanceCents: 10000,
      escrowDeductionCents: 5000,
      insuranceDeductionCents: 0,
      otherDeductionCents: 2500,
      otherDeductionNote: "ELD tablet mount",
      basePayCents: 210900,
      totalDeductionsCents: 17500,
      netPayCents: 214400,
      status: "DRAFT",
      paymentMethod: "BANK_ACH",
      notes: "Clean week — zero late deliveries",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bounded list query succeeds; unbounded or >200 list fails
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/driver_settlements`)
      .orderBy("payPeriodEndMillis", "desc")
      .limit(200)
      .get()
  );
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/driver_settlements`).get());
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/driver_settlements`).limit(201).get());

  // Quick status update succeeds
  await assertSucceeds(
    stlRef.update({
      status: "PAID",
      updatedAt: pastDate(2000),
    })
  );

  // Reject invalid payStructure
  await assertFails(
    stlRef.update({
      payStructure: "HOURLY_UNKNOWN",
      updatedAt: pastDate(1500),
    })
  );

  // Reject end date before start date
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_bad_dates").set({
      userId: ALICE_UID,
      truckId: "truck_901",
      truckName: "Unit #901 Kenworth",
      driverName: "Bad Dates",
      settlementNumber: "STL-BAD-01",
      payPeriodStartMillis: endMs,
      payPeriodEndMillis: startMs,
      payStructure: "FLAT_WEEKLY",
      grossRevenueCents: 0,
      driverPercent: 28,
      loadedMiles: 0,
      ratePerMileCents: 0,
      flatPayCents: 180000,
      bonusAccessorialCents: 0,
      reimbursementCents: 0,
      fuelAdvanceCents: 0,
      escrowDeductionCents: 0,
      insuranceDeductionCents: 0,
      otherDeductionCents: 0,
      basePayCents: 180000,
      totalDeductionsCents: 0,
      netPayCents: 180000,
      status: "DRAFT",
      paymentMethod: "BANK_ACH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject orphan truckId
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/driver_settlements`).doc("stl_bad_truck").set({
      userId: ALICE_UID,
      truckId: "ghost_truck",
      truckName: "Ghost Truck",
      driverName: "Ghost Driver",
      settlementNumber: "STL-GHOST-01",
      payPeriodStartMillis: startMs,
      payPeriodEndMillis: endMs,
      payStructure: "FLAT_WEEKLY",
      grossRevenueCents: 0,
      driverPercent: 28,
      loadedMiles: 0,
      ratePerMileCents: 0,
      flatPayCents: 180000,
      bonusAccessorialCents: 0,
      reimbursementCents: 0,
      fuelAdvanceCents: 0,
      escrowDeductionCents: 0,
      insuranceDeductionCents: 0,
      otherDeductionCents: 0,
      basePayCents: 180000,
      totalDeductionsCents: 0,
      netPayCents: 180000,
      status: "DRAFT",
      paymentMethod: "BANK_ACH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    stlRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Truck rename update succeeds
  await assertSucceeds(
    stlRef.update({
      truckName: "Unit #901 T680",
      updatedAt: pastDate(500),
    })
  );

  // Delete succeeds
  await assertSucceeds(stlRef.delete());
});

// --- DRIVER PROFILES (SINGLETON 'default') ---

test("Driver profile enforces singleton ID, owner isolation, valid CDL class, and immutable timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(8000);

  const profileRef = aliceDb.collection(`users/${ALICE_UID}/driver_profiles`).doc("default");

  // Unauthenticated access fails
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/driver_profiles`).doc("default").get());

  // Non-singleton doc ID fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/driver_profiles`).doc("custom_id").set({
      userId: ALICE_UID,
      fullName: "Alex Rivera",
      cdlClass: "CLASS_A",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid create succeeds
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      fullName: "Alex Rivera",
      handleOrNickname: "LoneStar 77",
      phone: "214-555-0192",
      email: "alex@lonestarfreight.com",
      companyName: "Lone Star Freight LLC",
      mcNumber: "MC-998123",
      dotNumber: "3456789",
      cdlNumber: "TX-8829104",
      cdlClass: "CLASS_A",
      cdlState: "TX",
      cdlEndorsements: "H,N,T",
      cdlExpirationMillis: Date.now() + 86400000 * 365,
      medicalCardExpirationMillis: Date.now() + 86400000 * 180,
      homeBaseCityState: "Dallas, TX",
      yearsExperience: 9,
      emergencyContactName: "Maria Rivera",
      emergencyContactPhone: "214-555-0140",
      bioOrNotes: "Reefer & dry van OTR",
      photoBase64: "iVBORw0KGgoAAAANSUhEUg==",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List is forbidden on singleton collection
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/driver_profiles`).limit(10).get());

  // Owner get succeeds; Bob cannot get or update
  await assertSucceeds(profileRef.get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/driver_profiles`).doc("default").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/driver_profiles`).doc("default").update({
      fullName: "Hijacked",
      updatedAt: pastDate(2000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    profileRef.update({
      fullName: "Alex M. Rivera",
      yearsExperience: 10,
      photoBase64: null,
      updatedAt: pastDate(2000),
    })
  );

  // Invalid CDL class rejected
  await assertFails(
    profileRef.update({
      cdlClass: "CLASS_Z",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    profileRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Delete succeeds
  await assertSucceeds(profileRef.delete());
});

// --- DVIR INSPECTIONS (FMCSA 49 CFR 396.11) ---

test("Owner can create, list, update, certify corrective action, and delete DVIR inspections; cross-user and invalid payloads denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);

  // Seed truck for Alice
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/trucks`).doc("truck_dvir_1").set({
      userId: ALICE_UID,
      name: "Unit #501 Cascadia",
      odometerMiles: 412500,
      monthlyPaymentCents: 245000,
      monthlyInsuranceCents: 98000,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  const dvirRef = aliceDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_1");

  // Unauthenticated access denied
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dvir_inspections`).limit(50).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_unauth").set({
      userId: ALICE_UID,
      truckId: "truck_dvir_1",
      truckName: "Unit #501 Cascadia",
      inspectionType: "PRE_TRIP",
      vehiclePreset: "TRACTOR_TRAILER",
      inspectionDateMillis: Date.now(),
      odometerMiles: 412500,
      driverName: "Alex Rivera",
      checkedItemIds: ["air_brakes"],
      defectItemIds: [],
      outOfServiceDefect: false,
      status: "SATISFACTORY",
      driverCertified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid Kotlin-mirrored create succeeds
  await assertSucceeds(
    dvirRef.set({
      userId: ALICE_UID,
      truckId: "truck_dvir_1",
      truckName: "Unit #501 Cascadia",
      inspectionType: "PRE_TRIP",
      vehiclePreset: "TRACTOR_TRAILER",
      inspectionDateMillis: Date.now() - 1000,
      odometerMiles: 412650,
      trailerNumber: "TRL-5309",
      locationLabel: "Dallas, TX",
      driverName: "Alex Rivera",
      checkedItemIds: ["engine_fluids", "steering_belts", "steer_tires"],
      defectItemIds: ["lights_signals"],
      outOfServiceDefect: true,
      status: "DEFECTS_NOTED",
      defectNotes: "Right rear trailer marker lamp out",
      driverCertified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bounded list succeeds; unbounded list denied
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dvir_inspections`).limit(100).get());
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/dvir_inspections`).get());

  // Cross-user read/update/delete denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dvir_inspections`).limit(50).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_1").update({
      status: "DEFECTS_CORRECTED",
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_1").delete());

  // Corrective action partial update succeeds
  await assertSucceeds(
    dvirRef.update({
      status: "DEFECTS_CORRECTED",
      outOfServiceDefect: false,
      correctiveActionNotes: "Replaced LED marker lamp at TA shop",
      mechanicSignOff: "TA Shop #214 - M. Lopez",
      updatedAt: pastDate(2000),
    })
  );

  // Batch truck rename update succeeds
  await assertSucceeds(
    dvirRef.update({
      truckName: "Unit #501 Cascadia Evolution",
      updatedAt: pastDate(1000),
    })
  );

  // Invalid enum values rejected
  await assertFails(
    dvirRef.update({
      status: "UNKNOWN_STATUS",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/dvir_inspections`).doc("dvir_bad_truck").set({
      userId: ALICE_UID,
      truckId: "nonexistent_truck",
      truckName: "Ghost Rig",
      inspectionType: "POST_TRIP",
      vehiclePreset: "BOBTAIL_SOLO",
      inspectionDateMillis: Date.now() - 1000,
      odometerMiles: 100000,
      driverName: "Alex Rivera",
      checkedItemIds: ["air_brakes"],
      defectItemIds: [],
      outOfServiceDefect: false,
      status: "SATISFACTORY",
      driverCertified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt rejected
  await assertFails(
    dvirRef.update({
      createdAt: pastDate(400),
      updatedAt: pastDate(400),
    })
  );

  // Delete succeeds
  await assertSucceeds(dvirRef.delete());
});



