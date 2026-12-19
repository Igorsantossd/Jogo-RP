const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_igor";
const ADMIN_EMAIL = "igordapop2020@gmail.com";
const PLAYER_A = "player_alpha";
const PLAYER_B = "player_bravo";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function past(ms = 2000) {
  return new Date(Date.now() - ms);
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

test("Unauthenticated users cannot read or write any RP collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("houses").get());
  await assertFails(db.collection("vehicles").get());
  await assertFails(db.collection("jobs").get());
  await assertFails(db.collection("citizens").doc(PLAYER_A).get());
  await assertFails(db.collection("admin_logs").get());
});

test("Spoofed unverified admin email is rejected from ADM operations", async () => {
  const db = spoofedAdminContext().firestore();
  await assertFails(
    db.collection("jobs").doc("job_police").set({
      title: "Fake Police",
      faction: "POLICIA",
      salary: 99999,
      shiftBonus: 0,
      hiringOpen: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(
    db.collection("houses").doc("house_1").set({
      name: "Fake Mansion",
      district: "Centro",
      tier: "MANSAO",
      price: 1,
      garageSlots: 6,
      mapX: 0.5,
      mapY: 0.5,
      ownerId: "",
      ownerName: "",
      forSale: true,
      locked: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(db.collection("admin_logs").get());
});

test("ADM has total power over houses, cars, jobs, salaries, and logs", async () => {
  const db = adminContext().firestore();

  // Create house
  await assertSucceeds(
    db.collection("houses").doc("house_mansion").set({
      name: "Mansão Sol Nascente",
      district: "Vinewood Hills",
      tier: "MANSAO",
      price: 1200000,
      garageSlots: 6,
      mapX: 0.72,
      mapY: 0.25,
      ownerId: "",
      ownerName: "",
      forSale: true,
      locked: false,
      description: "Vista panorâmica e piscina infinita.",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Update house price & assign owner directly
  await assertSucceeds(
    db.collection("houses").doc("house_mansion").update({
      price: 950000,
      ownerId: PLAYER_A,
      ownerName: "Lucas Silva",
      forSale: false,
      updatedAt: past(500),
    })
  );

  // Create vehicle in dealership
  await assertSucceeds(
    db.collection("vehicles").doc("car_apex").set({
      name: "Apex V12",
      brand: "Aurelia",
      category: "SUPERCARRO",
      price: 680000,
      topSpeedKmh: 365,
      acceleration: 2.6,
      colorHex: "#F5B942",
      inStock: true,
      stockCount: 5,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Update vehicle price & speed
  await assertSucceeds(
    db.collection("vehicles").doc("car_apex").update({
      price: 520000,
      topSpeedKmh: 380,
      updatedAt: past(500),
    })
  );

  // Create job and modify salary
  await assertSucceeds(
    db.collection("jobs").doc("job_pm").set({
      title: "Polícia Militar",
      faction: "POLICIA",
      salary: 4500,
      shiftBonus: 1200,
      hiringOpen: true,
      description: "Patrulha urbana e abordagens.",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  await assertSucceeds(
    db.collection("jobs").doc("job_pm").update({
      salary: 7500,
      shiftBonus: 2000,
      updatedAt: past(500),
    })
  );

  // Immutable admin audit log
  await assertSucceeds(
    db.collection("admin_logs").doc("log_1").set({
      adminId: ADMIN_UID,
      action: "AJUSTE_SALARIO",
      target: "Polícia Militar",
      details: "Salário alterado para $7.500",
      createdAt: past(),
    })
  );
  await assertFails(db.collection("admin_logs").doc("log_1").delete());
});

test("Regular citizen isolation, anti-cheat rules, and house/car actions", async () => {
  const admDb = adminContext().firestore();
  const aDb = testEnv.authenticatedContext(PLAYER_A).firestore();
  const bDb = testEnv.authenticatedContext(PLAYER_B).firestore();

  // Seed a house, car, and job as ADM
  await admDb.collection("houses").doc("h1").set({
    name: "Casa Praia",
    district: "Praia do Sol",
    tier: "MEDIA",
    price: 120000,
    garageSlots: 2,
    mapX: 0.25,
    mapY: 0.65,
    ownerId: "",
    ownerName: "",
    forSale: true,
    locked: false,
    createdAt: past(),
    updatedAt: past(),
  });
  await admDb.collection("vehicles").doc("v1").set({
    name: "Pulse 1.6",
    brand: "Nova Motors",
    category: "POPULAR",
    price: 35000,
    topSpeedKmh: 195,
    acceleration: 8.4,
    colorHex: "#00D4FF",
    inStock: true,
    stockCount: 10,
    createdAt: past(),
    updatedAt: past(),
  });

  // Citizen A creates own profile with starting balance
  await assertSucceeds(
    aDb.collection("citizens").doc(PLAYER_A).set({
      userId: PLAYER_A,
      displayName: "Carlos RP",
      faction: "CIVIL",
      jobId: "job_driver",
      jobTitle: "Motorista",
      cash: 5000,
      bank: 15000,
      salaryOverride: 0,
      wantedLevel: 0,
      shiftsCompleted: 0,
      posX: 0.5,
      posY: 0.5,
      role: "CITIZEN",
      frozen: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Cannot self-assign ADMIN role or huge cash
  await assertFails(
    bDb.collection("citizens").doc(PLAYER_B).set({
      userId: PLAYER_B,
      displayName: "Hacker",
      faction: "GANGUE",
      jobId: "job_driver",
      jobTitle: "Hacker",
      cash: 999999,
      bank: 999999,
      salaryOverride: 50000,
      wantedLevel: 0,
      shiftsCompleted: 0,
      posX: 0.5,
      posY: 0.5,
      role: "ADMIN",
      frozen: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Cross-user citizen read/write denied
  await assertFails(bDb.collection("citizens").doc(PLAYER_A).get());
  await assertFails(bDb.collection("citizens").get());
  await assertFails(bDb.collection("citizens").doc(PLAYER_A).update({ cash: 0, updatedAt: past(500) }));

  // Player A can buy available house, lock it, and Player B cannot touch it
  await assertSucceeds(
    aDb.collection("houses").doc("h1").update({
      ownerId: PLAYER_A,
      ownerName: "Carlos RP",
      forSale: false,
      locked: false,
      updatedAt: past(500),
    })
  );
  await assertSucceeds(
    aDb.collection("houses").doc("h1").update({
      locked: true,
      updatedAt: past(200),
    })
  );
  await assertFails(
    bDb.collection("houses").doc("h1").update({
      ownerId: PLAYER_B,
      ownerName: "B",
      forSale: false,
      locked: false,
      updatedAt: past(100),
    })
  );

  // Player A cannot modify dealership price or job salary
  await assertFails(aDb.collection("vehicles").doc("v1").update({ price: 1, updatedAt: past(100) }));

  // Player A can buy vehicle into own garage and query own vehicles
  await assertSucceeds(
    aDb.collection("owned_vehicles").doc("ov_1").set({
      ownerId: PLAYER_A,
      ownerName: "Carlos RP",
      vehicleId: "v1",
      name: "Pulse 1.6",
      brand: "Nova Motors",
      category: "POPULAR",
      topSpeedKmh: 195,
      purchasePrice: 35000,
      colorHex: "#00D4FF",
      plate: "NVS1234",
      parked: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    aDb.collection("owned_vehicles").where("ownerId", "==", PLAYER_A).get()
  );
  await assertFails(bDb.collection("owned_vehicles").where("ownerId", "==", PLAYER_A).get());
  await assertFails(bDb.collection("owned_vehicles").get());

  // Citizen cannot send official ADM decree
  await assertFails(
    aDb.collection("city_messages").doc("msg_fake").set({
      senderId: PLAYER_A,
      senderName: "Carlos RP",
      faction: "ADMIN",
      channel: "DECRETO",
      text: "Agora eu sou adm",
      announcement: true,
      createdAt: past(),
    })
  );

  // Normal RP radio message succeeds
  await assertSucceeds(
    aDb.collection("city_messages").doc("msg_ok").set({
      senderId: PLAYER_A,
      senderName: "Carlos RP",
      faction: "CIVIL",
      channel: "GERAL",
      text: "Alguém na praça central?",
      announcement: false,
      createdAt: past(),
    })
  );

  // ADM can list all citizens and evict/freeze
  await assertSucceeds(admDb.collection("citizens").get());
  await assertSucceeds(admDb.collection("owned_vehicles").get());
  await assertSucceeds(
    admDb.collection("citizens").doc(PLAYER_A).update({
      salaryOverride: 12000,
      bank: 500000,
      updatedAt: past(100),
    })
  );
  await assertSucceeds(
    admDb.collection("houses").doc("h1").update({
      ownerId: "",
      ownerName: "",
      forSale: true,
      locked: false,
      updatedAt: past(100),
    })
  );
});
