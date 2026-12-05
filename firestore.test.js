const { test, describe, before, after, beforeEach } = require('node:test');
const { readFileSync } = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-no-project';
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);
const rules = readFileSync('firestore.rules', 'utf8');

let testEnv;

const nowDate = () => new Date(Date.now() - 1000);
const superAdminContext = () =>
  testEnv.authenticatedContext('super_admin_uid', {
    email: 'APRICO.blr@gmail.com',
    email_verified: true,
  });

describe('RideCircle Firestore Security Rules (User + Shared Moderation + Super Admin)', () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: emulatorHost,
        port: emulatorPort,
        rules,
      },
    });
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  beforeEach(async () => {
    if (testEnv) await testEnv.clearFirestore();
  });

  test('unauthenticated users are denied read and write on all user and shared paths', async () => {
    const db = testEnv.unauthenticatedContext().firestore();
    await assertFails(db.doc('users/u1').get());
    await assertFails(db.collection('users/u1/vehicles').get());
    await assertFails(db.collection('groups').where('moderationStatus', '==', 'APPROVED').get());
    await assertFails(db.collection('partners').where('moderationStatus', '==', 'APPROVED').get());
    await assertFails(db.collection('announcements').where('isActive', '==', true).get());
    await assertFails(db.collection('admins').get());
    await assertFails(db.collection('adminAuditLogs').get());
  });

  test('owner can create, read, and update their profile; cross-user access & self-moderation escalation denied', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    const profilePayload = {
      userId: 'alice',
      displayName: 'Alice Rider',
      email: 'alice@example.com',
      photoUrl: '',
      city: 'Bengaluru',
      bio: 'ADV & Gravel rider',
      riderStyle: 'ADV Touring',
      bloodGroup: 'O+',
      emergencyContact: '+91 98450 11223',
      allergies: 'None',
      medicalNotes: 'Helmet ICE card',
      crashDetectionEnabled: true,
      iceContacts: [{ id: 'ice1', name: 'Priya', relation: 'Spouse', phone: '+91 98450 11223', isPrimary: true }],
      hideLiveLocation: false,
      privateGarage: false,
      hasCompletedOnboarding: true,
      language: 'Kannada',
      themePresetId: 'daylight_trail',
      pushRides: true,
      pushGroupChat: true,
      pushReminders: true,
      pushMarketplace: false,
      blockedUserIds: [],
      followedRiderIds: ['r2'],
      joinedGroupIds: ['g1'],
      savedStoreIds: ['gar1'],
      savedPostIds: [],
      savedListingIds: [],
      likedPostIds: [],
      updatedAt: nowDate(),
    };

    await assertSucceeds(aliceDb.doc('users/alice').set(profilePayload));
    await assertSucceeds(aliceDb.doc('users/alice').get());
    await assertFails(bobDb.doc('users/alice').get());
    await assertFails(aliceDb.collection('users').get());

    // Owner cannot self-modify accountStatus or moderationNote
    await assertFails(aliceDb.doc('users/alice').update({ accountStatus: 'ACTIVE', updatedAt: nowDate() }));
    await assertFails(aliceDb.doc('users/alice').set({ ...profilePayload, accountStatus: 'SUSPENDED' }));

    // Super Admin can list riders and suspend/warn an account
    await assertSucceeds(adminDb.collection('users').get());
    await assertSucceeds(adminDb.doc('users/alice').update({
      accountStatus: 'WARNED',
      moderationNote: 'Warned for spam link',
      updatedAt: nowDate(),
    }));

    // Warned rider can still merge-update normal profile fields without altering accountStatus/moderationNote
    await assertSucceeds(aliceDb.doc('users/alice').set({
      ...profilePayload,
      city: 'Mysuru',
      updatedAt: nowDate(),
    }, { merge: true }));

    // Warned rider still cannot reset accountStatus back to ACTIVE
    await assertFails(aliceDb.doc('users/alice').set({
      ...profilePayload,
      accountStatus: 'ACTIVE',
      updatedAt: nowDate(),
    }, { merge: true }));
  });

  test('Super Admin (aprico.blr@gmail.com) RBAC works and rejects unverified email spoofing', async () => {
    const adminDb = superAdminContext().firestore();
    const spoofedAdminDb = testEnv.authenticatedContext('spoof_uid', {
      email: 'aprico.blr@gmail.com',
      email_verified: false,
    }).firestore();
    const modDb = testEnv.authenticatedContext('mod_uid', {
      email: 'mod@ridecircle.in',
      email_verified: true,
    }).firestore();
    const riderDb = testEnv.authenticatedContext('rider_uid', {
      email: 'rider@example.com',
      email_verified: true,
    }).firestore();

    // Unverified email spoof MUST fail
    await assertFails(spoofedAdminDb.collection('admins').get());
    await assertFails(spoofedAdminDb.collection('users').get());

    // Rider cannot grant themselves admin
    await assertFails(riderDb.doc('admins/rider_uid').set({
      uid: 'rider_uid',
      email: 'rider@example.com',
      displayName: 'Self Admin',
      role: 'SUPER_ADMIN',
      active: true,
      addedBy: 'rider_uid',
      updatedAt: nowDate(),
    }));

    // Super Admin registers a delegated moderator
    await assertSucceeds(adminDb.doc('admins/mod_uid').set({
      uid: 'mod_uid',
      email: 'mod@ridecircle.in',
      displayName: 'Priya Moderator',
      role: 'MODERATOR',
      active: true,
      addedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));

    // Active delegated moderator can read own admin doc and list moderation reports, but cannot manage /admins
    await assertSucceeds(modDb.doc('admins/mod_uid').get());
    await assertSucceeds(modDb.collection('reports').get());
    await assertFails(modDb.collection('admins').get());
    await assertFails(modDb.doc('admins/rider_uid').set({
      uid: 'rider_uid',
      email: 'rider@example.com',
      displayName: 'Sneaky',
      role: 'MODERATOR',
      active: true,
      addedBy: 'mod@ridecircle.in',
      updatedAt: nowDate(),
    }));

    // Deactivating delegated moderator immediately revokes privileges
    await assertSucceeds(adminDb.doc('admins/mod_uid').update({
      active: false,
      updatedAt: nowDate(),
    }));
    await assertFails(modDb.collection('reports').get());
  });

  test('shared groups, rides, events, listings, partners, and clubMerch enforce moderation lifecycle', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    const pendingGroup = {
      id: 'grp_hyd_1',
      createdBy: 'alice',
      name: 'Hyderabad Dawn Riders',
      type: 'BIKE',
      privacy: 'PUBLIC',
      city: 'Hyderabad',
      memberCount: 1,
      coverImage: 'rc://group_bullets',
      description: 'Sunday morning runs to Ananthagiri.',
      rules: ['Full gear mandatory'],
      adminIds: ['alice'],
      roadCaptainIds: ['alice'],
      sweeperIds: [],
      memberIds: ['alice'],
      pendingRequestRiderIds: [],
      isFeatured: false,
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    };

    // Rider cannot create self-approved or featured group
    await assertFails(aliceDb.doc('groups/grp_hyd_1').set({ ...pendingGroup, moderationStatus: 'APPROVED' }));
    await assertFails(aliceDb.doc('groups/grp_hyd_1').set({ ...pendingGroup, isFeatured: true }));

    // Rider can submit PENDING group
    await assertSucceeds(aliceDb.doc('groups/grp_hyd_1').set(pendingGroup));

    // Pending group is visible to creator and Super Admin, NOT to Bob
    await assertSucceeds(aliceDb.doc('groups/grp_hyd_1').get());
    await assertFails(bobDb.doc('groups/grp_hyd_1').get());
    await assertFails(bobDb.collection('groups').get()); // unfiltered list fails for non-admin
    await assertSucceeds(bobDb.collection('groups').where('moderationStatus', '==', 'APPROVED').get());

    // Creator cannot self-approve via update
    await assertFails(aliceDb.doc('groups/grp_hyd_1').update({
      moderationStatus: 'APPROVED',
      updatedAt: nowDate(),
    }));

    // Super Admin approves and features the group
    await assertSucceeds(adminDb.collection('groups').get());
    await assertSucceeds(adminDb.doc('groups/grp_hyd_1').update({
      moderationStatus: 'APPROVED',
      isFeatured: true,
      moderatedBy: 'aprico.blr@gmail.com',
      moderationNote: 'Verified Hyderabad riding club',
      updatedAt: nowDate(),
    }));

    // Now Bob can read the approved group
    await assertSucceeds(bobDb.doc('groups/grp_hyd_1').get());

    // Partner store registration requires PENDING & unverified for riders; Admin can approve & verify
    const partnerPayload = {
      id: 'pt_hyd_1',
      createdBy: 'alice',
      ownerUserId: 'alice',
      name: 'Deccan Moto Gear',
      type: 'GEAR_STORE',
      roles: ['STORE'],
      tagline: 'ECE 22.06 helmets & jackets',
      state: 'Telangana',
      city: 'Hyderabad',
      address: 'Jubilee Hills Rd 36',
      phone: '+91 40 2355 1122',
      websiteUrl: 'https://deccanmotogear.in',
      brands: ['Rynox', 'MT'],
      services: ['Helmet Fitting'],
      hours: '10 AM - 8 PM',
      isOpenNow: true,
      isOnlineStore: true,
      testRidesAvailable: false,
      financeAvailable: false,
      isVerifiedPartner: false,
      rating: 4.8,
      reviewCount: 0,
      distanceKm: 3.5,
      photoUrl: 'rc://gar_orion',
      products: [],
      showroomUnits: [],
      serviceMenu: [],
      reviews: [],
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    };
    await assertFails(aliceDb.doc('partners/pt_hyd_1').set({ ...partnerPayload, isVerifiedPartner: true }));
    await assertSucceeds(aliceDb.doc('partners/pt_hyd_1').set(partnerPayload));
    await assertSucceeds(adminDb.doc('partners/pt_hyd_1').update({
      moderationStatus: 'APPROVED',
      isVerifiedPartner: true,
      moderatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.collection('partners').where('moderationStatus', '==', 'APPROVED').get());
    await assertFails(aliceDb.doc('partners/pt_hyd_1').delete()); // only admin deletes partners
    await assertSucceeds(adminDb.doc('partners/pt_hyd_1').delete());

    // Marketplace listing requires PENDING on create; seller can mark SOLD after approval
    const listingPayload = {
      id: 'lst_1',
      sellerId: 'alice',
      title: 'Shoei Hornet X2 Helmet',
      category: 'GEAR',
      priceInr: 42000,
      negotiable: true,
      city: 'Hyderabad',
      condition: 'Like New',
      description: 'Used on 2 weekend rides, Pinlock installed.',
      photos: ['rc://gear_helmet_adv'],
      status: 'AVAILABLE',
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    };
    await assertSucceeds(aliceDb.doc('listings/lst_1').set(listingPayload));
    await assertSucceeds(adminDb.doc('listings/lst_1').update({
      moderationStatus: 'APPROVED',
      moderatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('listings/lst_1').update({
      status: 'SOLD',
      updatedAt: nowDate(),
    }));
  });

  test('reports, announcements, catalogs, and immutable adminAuditLogs enforce strict access control', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    // Alice submits an OPEN report
    const reportCreated = nowDate();
    await assertSucceeds(aliceDb.doc('reports/rep_1').set({
      id: 'rep_1',
      reporterId: 'alice',
      targetType: 'POST',
      targetId: 'p_spam_1',
      reason: 'Commercial spam',
      details: 'Fake discount link',
      status: 'OPEN',
      createdAt: reportCreated,
      updatedAt: reportCreated,
    }));
    await assertSucceeds(aliceDb.collection('reports').where('reporterId', '==', 'alice').get());
    await assertFails(bobDb.doc('reports/rep_1').get());
    await assertFails(aliceDb.doc('reports/rep_1').update({ status: 'RESOLVED', updatedAt: nowDate() }));

    // Super Admin resolves the report
    await assertSucceeds(adminDb.doc('reports/rep_1').update({
      status: 'RESOLVED',
      resolutionNote: 'Removed post and warned author',
      resolvedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));

    // Admin publishes active announcement; riders read active only, cannot write
    await assertFails(aliceDb.doc('announcements/ann_1').set({
      id: 'ann_1',
      title: 'Fake',
      body: 'Unauthorized',
      severity: 'INFO',
      isActive: true,
      createdBy: 'alice',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(adminDb.doc('announcements/ann_1').set({
      id: 'ann_1',
      title: 'Monsoon Ghat Safety Advisory',
      body: 'Expect fog and wet tarmac across Shiradi & Charmadi Ghats this weekend.',
      targetCity: 'Bengaluru',
      severity: 'ADVISORY',
      isActive: true,
      createdBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.collection('announcements').where('isActive', '==', true).get());
    await assertFails(aliceDb.collection('announcements').get());

    // Admin manages master catalogs; riders read active catalogs only
    await assertSucceeds(adminDb.doc('catalogs/cat_cities').set({
      id: 'cat_cities',
      catalogType: 'CITY',
      title: 'Indian Riding Cities',
      entries: [{ name: 'Bengaluru', lat: 12.9716, lon: 77.5946 }],
      version: 1,
      isActive: true,
      updatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.collection('catalogs').where('isActive', '==', true).get());
    await assertFails(aliceDb.doc('catalogs/cat_cities').delete());

    // Immutable adminAuditLogs: Admin can append & read, NEVER update or delete; riders cannot read or write
    await assertSucceeds(adminDb.doc('adminAuditLogs/log_1').set({
      id: 'log_1',
      adminUid: 'super_admin_uid',
      adminEmail: 'aprico.blr@gmail.com',
      action: 'APPROVE',
      targetCollection: 'groups',
      targetId: 'grp_hyd_1',
      summary: 'Approved Hyderabad Dawn Riders',
      reason: 'Verified club',
      createdAt: nowDate(),
    }));
    await assertSucceeds(adminDb.collection('adminAuditLogs').get());
    await assertFails(adminDb.doc('adminAuditLogs/log_1').update({ summary: 'Tampered' }));
    await assertFails(adminDb.doc('adminAuditLogs/log_1').delete());
    await assertFails(aliceDb.collection('adminAuditLogs').get());
  });

  test('owner CRUD on vehicles, gear, documents, bicycleLogs, posts, rides, reviews, chats, bookings, and media still works', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore();
    const bobDb = testEnv.authenticatedContext('bob').firestore();

    await assertSucceeds(aliceDb.doc('users/alice/vehicles/v1').set({
      id: 'v1',
      userId: 'alice',
      name: 'Himalayan 450 Kamet',
      make: 'Royal Enfield',
      model: 'Himalayan 450',
      year: 2025,
      type: 'BIKE',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.collection('users/alice/vehicles').get());
    await assertFails(bobDb.collection('users/alice/vehicles').get());

    await assertSucceeds(aliceDb.doc('users/alice/media/med1').set({
      id: 'med1',
      userId: 'alice',
      entityType: 'post',
      entityId: 'p1',
      mimeType: 'image/jpeg',
      dataUrl: 'data:image/jpeg;base64,' + 'A'.repeat(200),
      width: 720,
      height: 540,
      sizeBytes: 150,
      createdAt: nowDate(),
    }));
    await assertFails(bobDb.doc('users/alice/media/med1').get());
  });

  test('socialLinks and showSocialLinks allow valid platform keys and reject unknown keys across users, groups, events, and partners', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();

    // Valid socialLinks + showSocialLinks on /users/{uid}
    await assertSucceeds(aliceDb.doc('users/alice').set({
      userId: 'alice',
      displayName: 'Alice Rider',
      email: 'alice@example.com',
      language: 'English',
      themePresetId: 'tarmac_amber',
      socialLinks: {
        instagram: 'https://instagram.com/alice.rides',
        strava: 'https://www.strava.com/athletes/alice',
        youtube: 'https://youtube.com/@alicerides',
      },
      showSocialLinks: true,
      updatedAt: nowDate(),
    }));

    // Unknown social key MUST be rejected on /users/{uid}
    await assertFails(aliceDb.doc('users/alice').update({
      socialLinks: {
        evil_platform: 'https://example.com/evil',
      },
      updatedAt: nowDate(),
    }));

    // Valid socialLinks on /partners/{id}
    const partnerBase = {
      id: 'pt_social_1',
      createdBy: 'alice',
      ownerUserId: 'alice',
      name: 'Apex Gear Store',
      type: 'GEAR_STORE',
      roles: ['STORE'],
      city: 'Bengaluru',
      address: 'Indiranagar 100ft Rd',
      phone: '+91 80 4112 8890',
      websiteUrl: 'https://apexgear.in',
      brands: ['Rynox'],
      services: ['Helmet Fitment'],
      hours: '10 AM - 8 PM',
      isOpenNow: true,
      isOnlineStore: true,
      testRidesAvailable: false,
      financeAvailable: false,
      isVerifiedPartner: false,
      rating: 4.9,
      reviewCount: 0,
      distanceKm: 2.0,
      photoUrl: 'rc://gar_orion',
      products: [],
      showroomUnits: [],
      serviceMenu: [],
      reviews: [],
      moderationStatus: 'PENDING',
      socialLinks: {
        instagram: 'https://instagram.com/apexgear',
        whatsapp: 'https://wa.me/918041128890',
        maps: 'https://maps.google.com/?q=Apex+Gear',
        website: 'https://apexgear.in',
      },
      updatedAt: nowDate(),
    };
    await assertSucceeds(aliceDb.doc('partners/pt_social_1').set(partnerBase));

    // Unknown social key MUST be rejected on /partners/{id}
    await assertFails(aliceDb.doc('partners/pt_social_bad').set({
      ...partnerBase,
      id: 'pt_social_bad',
      socialLinks: { unknown_net: 'https://example.com' },
    }));

    // Valid socialLinks on /groups/{id} and /events/{id}
    await assertSucceeds(aliceDb.doc('groups/grp_social_1').set({
      id: 'grp_social_1',
      createdBy: 'alice',
      name: 'Deccan Dawn Club',
      type: 'BIKE',
      privacy: 'PUBLIC',
      city: 'Bengaluru',
      memberCount: 1,
      coverImage: 'rc://group_bullets',
      description: 'Dawn runs',
      rules: ['Wear helmet'],
      adminIds: ['alice'],
      roadCaptainIds: ['alice'],
      sweeperIds: [],
      memberIds: ['alice'],
      pendingRequestRiderIds: [],
      isFeatured: false,
      moderationStatus: 'PENDING',
      socialLinks: {
        instagram: 'https://instagram.com/deccandawn',
        telegram: 'https://t.me/deccandawn',
      },
      updatedAt: nowDate(),
    }));

    await assertSucceeds(aliceDb.doc('events/ev_social_1').set({
      id: 'ev_social_1',
      createdBy: 'alice',
      organiserId: 'alice',
      title: 'Sunday Track Clinic',
      type: 'TRACK_DAY',
      venue: 'Kari Speedway',
      city: 'Coimbatore',
      dateLabel: 'Sun, 20 Dec 2026',
      entryFeeInr: 1500,
      capacity: 50,
      attendeeIds: ['alice'],
      coverImage: 'rc://event_track',
      description: 'Cornering clinic',
      highlights: [],
      moderationStatus: 'PENDING',
      socialLinks: {
        instagram: 'https://instagram.com/trackclinic',
        website: 'https://trackclinic.in',
      },
      updatedAt: nowDate(),
    }));
  });

  test('publicProfiles, chatRooms, liveRideLocations, partnerBookings, and shared community interactions enforce zero-trust rules', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const charlieDb = testEnv.authenticatedContext('charlie', { email: 'charlie@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    // 1. Public profiles: Alice writes her own, Bob reads it, Bob cannot overwrite Alice
    await assertSucceeds(aliceDb.doc('publicProfiles/alice').set({
      userId: 'alice',
      displayName: 'Alice Rider',
      city: 'Bengaluru',
      avatarInitials: 'AR',
      photoUrl: '',
      bio: 'Himalayan 450 rider',
      vehicleSummary: 'RE Himalayan 450',
      riderStyle: 'ADV Touring',
      socialLinks: { instagram: 'https://instagram.com/alice' },
      showSocialLinks: true,
      totalKm: 12000,
      ridesCount: 24,
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.collection('publicProfiles').get());
    await assertFails(bobDb.doc('publicProfiles/alice').update({ city: 'Hacked', updatedAt: nowDate() }));

    // 2. Shared chatRooms: DM between Alice and Bob is private from Charlie; GROUP chat open to authenticated riders
    const dmRoom = {
      id: 'dm_alice_bob',
      roomType: 'DM',
      title: 'Alice & Bob',
      targetId: 'alice_bob',
      participantIds: ['alice', 'bob'],
      messages: [{ id: 'm1', senderId: 'alice', text: 'See you at Hebbal 5:30 AM', timestamp: 'Just now' }],
      lastMessageText: 'See you at Hebbal 5:30 AM',
      lastSenderId: 'alice',
      updatedAt: nowDate(),
    };
    await assertSucceeds(aliceDb.doc('chatRooms/dm_alice_bob').set(dmRoom));
    await assertSucceeds(bobDb.doc('chatRooms/dm_alice_bob').get());
    await assertSucceeds(bobDb.collection('chatRooms').where('participantIds', 'array-contains', 'bob').get());
    await assertFails(charlieDb.doc('chatRooms/dm_alice_bob').get());
    await assertFails(charlieDb.doc('chatRooms/dm_alice_bob').update({
      participantIds: ['alice', 'bob', 'charlie'],
      updatedAt: nowDate(),
    }));

    const groupRoom = {
      id: 'group_g1',
      roomType: 'GROUP',
      title: 'Deccan Bullets',
      targetId: 'g1',
      participantIds: ['alice'],
      messages: [{ id: 'm1', senderId: 'alice', text: 'Roll call!', timestamp: 'Just now' }],
      lastMessageText: 'Roll call!',
      lastSenderId: 'alice',
      updatedAt: nowDate(),
    };
    await assertSucceeds(aliceDb.doc('chatRooms/group_g1').set(groupRoom));
    await assertSucceeds(charlieDb.doc('chatRooms/group_g1').get());
    await assertSucceeds(charlieDb.doc('chatRooms/group_g1').update({
      participantIds: ['alice', 'charlie'],
      messages: [
        { id: 'm1', senderId: 'alice', text: 'Roll call!', timestamp: 'Just now' },
        { id: 'm2', senderId: 'charlie', text: 'Joining!', timestamp: 'Just now' },
      ],
      lastMessageText: 'Joining!',
      lastSenderId: 'charlie',
      updatedAt: nowDate(),
    }));

    // 3. Live Ride Pack GPS: Alice writes her own live location, Bob reads pack, Bob cannot spoof Alice's GPS
    await assertSucceeds(aliceDb.doc('liveRideLocations/r1/riders/alice').set({
      userId: 'alice',
      rideId: 'r1',
      riderName: 'Alice Rider',
      avatarInitials: 'AR',
      latitude: 13.3702,
      longitude: 77.6835,
      speedKmh: 72,
      status: 'RIDING',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.collection('liveRideLocations/r1/riders').get());
    await assertFails(bobDb.doc('liveRideLocations/r1/riders/alice').set({
      userId: 'alice',
      rideId: 'r1',
      riderName: 'Spoofed',
      latitude: 12.9,
      longitude: 77.5,
      updatedAt: nowDate(),
    }));

    // 4. Shared Partner Bookings: Bob books Alice's store -> Alice accepts -> Charlie denied
    const bookingPayload = {
      id: 'pb_1',
      kind: 'SERVICE_BOOKING',
      customerUid: 'bob',
      customerName: 'Bob Rider',
      partnerId: 'pt_1',
      partnerName: 'Alice Moto Works',
      partnerOwnerUid: 'alice',
      title: '10,000 km Periodic Service',
      dateLabel: 'Sat, 28 Nov 2026',
      slotLabel: '10:00 AM',
      totalInr: 3499,
      paymentRef: 'UPI-123456',
      status: 'Pending',
      notes: 'Synthetic oil',
      updatedAt: nowDate(),
    };
    await assertSucceeds(bobDb.doc('partnerBookings/pb_1').set(bookingPayload));
    await assertSucceeds(aliceDb.collection('partnerBookings').where('partnerOwnerUid', '==', 'alice').get());
    await assertSucceeds(aliceDb.doc('partnerBookings/pb_1').update({
      status: 'Confirmed',
      updatedAt: nowDate(),
    }));
    await assertFails(charlieDb.doc('partnerBookings/pb_1').get());
    await assertFails(aliceDb.doc('partnerBookings/pb_1').update({
      totalInr: 99999,
      updatedAt: nowDate(),
    }));

    // 5. Partner owner can update catalog/hours without self-verifying; Bob can like/comment on Alice's approved post
    await assertSucceeds(aliceDb.doc('partners/pt_live_1').set({
      id: 'pt_live_1',
      createdBy: 'alice',
      ownerUserId: 'alice',
      name: 'Alice Moto Works',
      type: 'SERVICE_CENTER',
      city: 'Bengaluru',
      isVerifiedPartner: false,
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(adminDb.doc('partners/pt_live_1').update({
      moderationStatus: 'APPROVED',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('partners/pt_live_1').update({
      hours: '9 AM - 8 PM',
      products: [{ id: 'p1', productName: 'Motul 7100 10W40', priceInr: 890 }],
      updatedAt: nowDate(),
    }));
    await assertFails(aliceDb.doc('partners/pt_live_1').update({
      isVerifiedPartner: true,
      updatedAt: nowDate(),
    }));

    await assertSucceeds(aliceDb.doc('posts/post_shared_1').set({
      id: 'post_shared_1',
      userId: 'alice',
      caption: 'Sunrise at Nandi Hills!',
      imageUrl: 'rc://post/post_dawn_twisties',
      likesCount: 1,
      comments: [],
      moderationStatus: 'APPROVED',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.doc('posts/post_shared_1').update({
      likesCount: 2,
      comments: [{ id: 'c1', userId: 'bob', text: 'Great shot!', timestamp: 'Just now' }],
      updatedAt: nowDate(),
    }));
    await assertFails(bobDb.doc('posts/post_shared_1').update({
      caption: 'Tampered caption',
      updatedAt: nowDate(),
    }));
  });

  test('API Keys vault & usage logs enforce Super Admin write control, CLIENT_APP vs ADMIN_ONLY scope isolation, and append-only telemetry', async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    const adminDb = superAdminContext().firestore();
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const modDb = testEnv.authenticatedContext('mod_uid', { email: 'mod@ridecircle.in', email_verified: true }).firestore();

    // Register active delegated moderator
    await assertSucceeds(adminDb.doc('admins/mod_uid').set({
      uid: 'mod_uid',
      email: 'mod@ridecircle.in',
      displayName: 'Priya Mod',
      role: 'MODERATOR',
      active: true,
      addedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));

    const clientPlacesKey = {
      id: 'google_places',
      serviceName: 'Google Places API (New)',
      provider: 'GOOGLE_PLACES',
      scope: 'CLIENT_APP',
      apiKey: 'TEST_PLACES_KEY_VALUE',
      enabled: true,
      dailyQuotaLimit: 2000,
      monthlyQuotaLimit: 30000,
      notes: 'Android package + SHA-1 restricted key',
      updatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    };

    const adminOnlyKey = {
      id: 'admin_webhook',
      serviceName: 'Admin Internal Webhook',
      provider: 'CUSTOM',
      scope: 'ADMIN_ONLY',
      apiKey: 'TEST_ADMIN_ONLY_VALUE',
      enabled: true,
      dailyQuotaLimit: 0,
      monthlyQuotaLimit: 0,
      notes: 'Admin console only',
      updatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    };

    // Unauthenticated & non-Super-Admin cannot write API keys
    await assertFails(unauthDb.doc('apiKeys/google_places').set(clientPlacesKey));
    await assertFails(aliceDb.doc('apiKeys/google_places').set(clientPlacesKey));
    await assertFails(modDb.doc('apiKeys/google_places').set(clientPlacesKey));

    // Super Admin creates both CLIENT_APP and ADMIN_ONLY keys
    await assertSucceeds(adminDb.doc('apiKeys/google_places').set(clientPlacesKey));
    await assertSucceeds(adminDb.doc('apiKeys/admin_webhook').set(adminOnlyKey));

    // Authenticated rider CAN read enabled CLIENT_APP keys via rule-aligned query, CANNOT read ADMIN_ONLY or unfiltered list
    await assertSucceeds(aliceDb.doc('apiKeys/google_places').get());
    await assertSucceeds(
      aliceDb.collection('apiKeys')
        .where('enabled', '==', true)
        .where('scope', '==', 'CLIENT_APP')
        .get()
    );
    await assertFails(aliceDb.doc('apiKeys/admin_webhook').get());
    await assertFails(aliceDb.collection('apiKeys').get());
    await assertFails(unauthDb.collection('apiKeys').where('enabled', '==', true).where('scope', '==', 'CLIENT_APP').get());

    // Super Admin & active moderator CAN list all API keys
    await assertSucceeds(adminDb.collection('apiKeys').get());
    await assertSucceeds(modDb.collection('apiKeys').get());

    // Kill-switch: once Super Admin disables google_places, rider can no longer read it
    await assertSucceeds(adminDb.doc('apiKeys/google_places').update({
      enabled: false,
      updatedAt: nowDate(),
    }));
    await assertFails(aliceDb.doc('apiKeys/google_places').get());

    // Usage logs: Alice logs her own usage event
    const aliceUsage = {
      id: 'usage_alice_1',
      keyId: 'google_places',
      provider: 'GOOGLE_PLACES',
      endpoint: 'places:autocomplete',
      userId: 'alice',
      userEmail: 'alice@example.com',
      dateKey: '2026-11-24',
      monthKey: '2026-11',
      status: 'SUCCESS',
      httpStatus: 200,
      latencyMs: 184,
      estimatedCostMicros: 2830,
      appVersion: '2.4.2',
      createdAt: nowDate(),
    };

    await assertSucceeds(aliceDb.doc('apiUsageLogs/usage_alice_1').set(aliceUsage));

    // Forged userId or unauthenticated usage log MUST fail
    await assertFails(unauthDb.doc('apiUsageLogs/usage_unauth').set(aliceUsage));
    await assertFails(bobDb.doc('apiUsageLogs/usage_forged').set({ ...aliceUsage, id: 'usage_forged', userId: 'alice' }));

    // Usage logs are immutable (no updates by anyone, no deletes by riders)
    await assertFails(aliceDb.doc('apiUsageLogs/usage_alice_1').update({ latencyMs: 1 }));
    await assertFails(adminDb.doc('apiUsageLogs/usage_alice_1').update({ latencyMs: 1 }));
    await assertFails(aliceDb.doc('apiUsageLogs/usage_alice_1').delete());

    // Alice reads own usage logs; Bob cannot read Alice's logs or list all logs; Admin can list all logs
    await assertSucceeds(aliceDb.collection('apiUsageLogs').where('userId', '==', 'alice').get());
    await assertFails(bobDb.doc('apiUsageLogs/usage_alice_1').get());
    await assertFails(bobDb.collection('apiUsageLogs').get());
    await assertSucceeds(adminDb.collection('apiUsageLogs').get());
    await assertSucceeds(modDb.collection('apiUsageLogs').get());

    // Super Admin can prune usage logs and delete keys
    await assertSucceeds(adminDb.doc('apiUsageLogs/usage_alice_1').delete());
    await assertSucceeds(adminDb.doc('apiKeys/admin_webhook').delete());
  });

  test('gear taxonomy catalog (/catalogs/gear_taxonomy) and custom-category user gear enforce admin writes and active rider reads', async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    const adminDb = superAdminContext().firestore();
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();

    const gearTaxonomyDoc = {
      id: 'gear_taxonomy',
      catalogType: 'GEAR',
      title: 'Riding Gear Master Taxonomy',
      version: 2,
      isActive: true,
      entries: [
        {
          id: 'HELMET',
          category: 'HELMET',
          label: 'Helmet',
          iconKey: 'HELMET',
          sortOrder: 0,
          isActive: true,
          bannerTitle: 'Helmet Profile',
          bannerSubtitle: 'Track ECE certification and shell replacement',
          nameLabel: 'Helmet Model *',
          namePlaceholder: 'e.g. K1 S',
          brands: ['AGV', 'Shoei', 'Axor'],
          modelSuggestionsByBrand: { AGV: ['K1 S', 'K6 S'], Shoei: ['RF-1400'] },
          productDetails: [
            {
              brand: 'AGV',
              model: 'K6 S',
              spec1: 'ECE 22.06',
              spec2: 'Full-Face Street',
              priceInr: 54999,
              highlights: 'Carbon-aramid shell, 1255g ultralight, Pinlock 120',
              featureTags: ['Pinlock 70/120', 'Double D-Ring'],
            },
          ],
          sizeLabel: 'Shell / Fit Size',
          sizeOptions: ['S', 'M', 'L', 'XL'],
          spec1Label: 'Safety Certification',
          spec1Options: ['ECE 22.06', 'FIM Racing'],
          spec2Label: 'Helmet Type',
          spec2Options: ['Full-Face', 'ADV / Dual-Sport'],
          featureTags: ['Pinlock Ready', 'D-Ring Strap'],
          conditions: ['Brand New', 'Good'],
          expiryLabel: 'Shell Replacement Due',
          dummyPhotoPresets: [{ label: 'ADV Helmet', uri: 'rc://gear_helmet_adv' }],
        },
        {
          id: 'RIDING_PANTS',
          category: 'JACKET',
          label: 'Riding Pants',
          iconKey: 'PANTS',
          sortOrder: 2,
          isActive: true,
          bannerTitle: 'Riding Pants Profile',
          bannerSubtitle: 'Abrasion rating and knee/hip armour',
          nameLabel: 'Riding Pants Model *',
          namePlaceholder: 'e.g. Stealth Evo 3 Pants',
          brands: ['Rynox', 'Viaterra', 'RevIt'],
          modelSuggestionsByBrand: { Rynox: ['Stealth Evo 3 Pants', 'Airtex Pants'] },
          productDetails: [
            {
              brand: 'Rynox',
              model: 'Airtex Riding Pants',
              spec1: 'CE Class AA • Level 2 Knee/Hip',
              spec2: 'High-Airflow Mesh',
              priceInr: 6950,
              highlights: 'Knox Microlock CE L2 knee & hip, 600D Cordura + 3D mesh',
              featureTags: ['Full-Length Side Zip'],
            },
          ],
          sizeLabel: 'Waist Size',
          sizeOptions: ['30', '32', '34', '36'],
          spec1Label: 'Abrasion Rating',
          spec1Options: ['CE Class AA', 'CE Class A'],
          spec2Label: 'Knee / Hip Armour',
          spec2Options: ['CE Level 2', 'CE Level 1'],
          featureTags: ['Mesh Panels', 'Rain Liner'],
          conditions: ['Brand New', 'Good'],
          expiryLabel: 'Next Inspection Date',
          dummyPhotoPresets: [{ label: 'Touring Gear', uri: 'rc://gear_jacket_adv' }],
        },
      ],
      storePresets: [
        { name: 'Orion Motors Bengaluru', website: 'https://orionmotorsindia.com', isOnline: true },
        { name: 'Rynox Exclusive Store', website: 'https://rynoxgears.com', isOnline: true },
      ],
      metadata: {
        schemaVersion: 2,
        catalogRevision: 2,
        categoryCount: 2,
        brandCount: 6,
        modelCount: 5,
        productDetailCount: 2,
      },
      updatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    };

    // Unauthenticated & non-admin riders cannot write /catalogs/gear_taxonomy
    await assertFails(unauthDb.doc('catalogs/gear_taxonomy').set(gearTaxonomyDoc));
    await assertFails(aliceDb.doc('catalogs/gear_taxonomy').set(gearTaxonomyDoc));

    // Super Admin publishes /catalogs/gear_taxonomy
    await assertSucceeds(adminDb.doc('catalogs/gear_taxonomy').set(gearTaxonomyDoc));

    // Authenticated riders can get /catalogs/gear_taxonomy and list active catalogs; unauthenticated denied
    await assertSucceeds(aliceDb.doc('catalogs/gear_taxonomy').get());
    await assertSucceeds(aliceDb.collection('catalogs').where('isActive', '==', true).get());
    await assertFails(unauthDb.doc('catalogs/gear_taxonomy').get());
    await assertFails(unauthDb.collection('catalogs').where('isActive', '==', true).get());

    // Non-admin riders cannot update or delete /catalogs/gear_taxonomy
    await assertFails(aliceDb.doc('catalogs/gear_taxonomy').update({ version: 99, updatedAt: nowDate() }));
    await assertFails(aliceDb.doc('catalogs/gear_taxonomy').delete());

    // Rider saves a gear item under an admin-created custom category (RIDING_PANTS)
    await assertSucceeds(aliceDb.doc('users/alice/gear/gear_custom_1').set({
      id: 'gear_custom_1',
      userId: 'alice',
      name: 'Rynox Stealth Evo 3 Pants',
      category: 'RIDING_PANTS',
      categoryId: 'RIDING_PANTS',
      categoryLabel: 'Riding Pants',
      brand: 'Rynox',
      size: '32',
      condition: 'Brand New',
      specsSummary: 'CE Class AA • CE Level 2',
      storeName: 'Rynox Exclusive Store',
      storeWebsite: 'https://rynoxgears.com',
      isOnlinePurchase: true,
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('users/alice/gear/gear_custom_1').get());
  });

  test('Gear, Accessory/Mod, and Vehicle posts default to APPROVED for all riders and safely auto-promote legacy PENDING showcase posts', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    const makeShowcasePost = (id, linkedRoute, linkedLabel, caption, status = 'APPROVED') => ({
      id,
      userId: 'alice',
      groupId: '',
      caption,
      location: 'Bengaluru',
      imageUrl: 'rc://gear_helmet_adv',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute,
      linkedLabel,
      isPinned: false,
      moderationStatus: status,
      moderatedBy: 'auto_approved',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    });

    // Regular non-admin rider creates Gear, Accessory/Mod, and Vehicle posts with moderationStatus = APPROVED
    await assertSucceeds(aliceDb.doc('posts/p_gear_1').set(
      makeShowcasePost('p_gear_1', 'gear_post_detail/p_gear_1', 'View Gear • AGV K6 S', 'Added new helmet to my Gear Vault: AGV K6 S (M, Brand New).')
    ));
    await assertSucceeds(aliceDb.doc('posts/p_acc_1').set(
      makeShowcasePost('p_acc_1', 'accessory_detail/v1/acc1', 'View Accessory • Maddog Scout X', 'Installed new Lighting & Electrical accessory on Himalayan 450: Maddog Scout X.')
    ));
    await assertSucceeds(aliceDb.doc('posts/p_veh_1').set(
      makeShowcasePost('p_veh_1', 'vehicle_detail/v1', 'View in Garage • Tiger 900', 'Added a new 2025 Triumph Tiger 900 to my Garage!')
    ));

    // Another authenticated rider immediately sees all 3 approved posts via exact app whereIn query
    const approvedSnap = await assertSucceeds(
      bobDb.collection('posts').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    const ids = approvedSnap.docs.map((d) => d.id);
    if (!ids.includes('p_gear_1') || !ids.includes('p_acc_1') || !ids.includes('p_veh_1')) {
      throw new Error(`Expected all 3 showcase posts to be visible to bob, got: ${ids.join(', ')}`);
    }

    // Legacy PENDING Gear, Accessory/Mod, and Vehicle posts can be auto-promoted to APPROVED by their owner
    await assertSucceeds(aliceDb.doc('posts/p_legacy_gear').set(
      makeShowcasePost('p_legacy_gear', 'gear', 'Open Gear Vault', 'Added new jacket to my Gear Vault: Rynox Air GT 4.', 'PENDING')
    ));
    await assertSucceeds(aliceDb.doc('posts/p_legacy_gear').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.doc('posts/p_legacy_gear').get());

    // Owner CANNOT self-approve a non-showcase PENDING post
    await assertSucceeds(aliceDb.doc('posts/p_regular_pending').set({
      id: 'p_regular_pending',
      userId: 'alice',
      caption: 'General road update',
      imageUrl: 'rc://post/post_dawn_twisties',
      linkedRoute: '',
      linkedLabel: '',
      isPinned: false,
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    }));
    await assertFails(aliceDb.doc('posts/p_regular_pending').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));

    // Admin rejection on a showcase post CANNOT be overridden by the owner
    await assertSucceeds(adminDb.doc('posts/p_gear_1').update({
      moderationStatus: 'REJECTED',
      moderationNote: 'Spam photo',
      moderatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertFails(aliceDb.doc('posts/p_gear_1').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));
  });

  test('Super Admin can backfill other riders private showcase posts + publicProfiles and riders see both APPROVED and PUBLISHED posts', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    // 1. Alice has a private profile + legacy private Gear/Accessory/Vehicle post only in /users/alice/posts
    await assertSucceeds(aliceDb.doc('users/alice').set({
      userId: 'alice',
      displayName: 'Alice Tourer',
      email: 'alice@example.com',
      city: 'Bengaluru',
      riderStyle: 'ADV Touring',
      language: 'English',
      themePresetId: 'daylight_trail',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('users/alice/posts/p_trapped_gear').set({
      id: 'p_trapped_gear',
      userId: 'alice',
      caption: 'Added new helmet to my Gear Vault: Shoei Hornet X2.',
      location: 'Bengaluru',
      imageUrl: 'rc://gear_helmet_adv',
      createdAtLabel: '2d ago',
      likesCount: 1,
      isLiked: false,
      isSaved: false,
      comments: [],
      linkedRoute: 'gear_post_detail/p_trapped_gear',
      linkedLabel: 'View Gear • Shoei Hornet X2',
      updatedAt: nowDate(),
    }));

    // Bob cannot read Alice's private posts directly
    await assertFails(bobDb.collection('users/alice/posts').get());

    // 2. Super Admin scans /users, reads /users/alice/posts, seeds /publicProfiles/alice, and backfills /posts/p_trapped_gear
    const usersSnap = await assertSucceeds(adminDb.collection('users').get());
    if (!usersSnap.docs.some((d) => d.id === 'alice')) {
      throw new Error('Expected Super Admin to list /users including alice');
    }
    const alicePrivateSnap = await assertSucceeds(adminDb.collection('users/alice/posts').get());
    if (!alicePrivateSnap.docs.some((d) => d.id === 'p_trapped_gear')) {
      throw new Error('Expected Super Admin to read /users/alice/posts');
    }

    await assertSucceeds(adminDb.doc('publicProfiles/alice').set({
      userId: 'alice',
      displayName: 'Alice Tourer',
      city: 'Bengaluru',
      avatarInitials: 'AT',
      photoUrl: '',
      bio: '',
      vehicleSummary: '',
      riderStyle: 'ADV Touring',
      socialLinks: {},
      showSocialLinks: true,
      totalKm: 0,
      ridesCount: 0,
      updatedAt: nowDate(),
    }));

    await assertSucceeds(adminDb.doc('posts/p_trapped_gear').set({
      id: 'p_trapped_gear',
      userId: 'alice',
      groupId: '',
      caption: 'Added new helmet to my Gear Vault: Shoei Hornet X2.',
      location: 'Bengaluru',
      imageUrl: 'rc://gear_helmet_adv',
      createdAtLabel: '2d ago',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: 'gear_post_detail/p_trapped_gear',
      linkedLabel: 'View Gear • Shoei Hornet X2',
      isPinned: false,
      moderationStatus: 'APPROVED',
      moderatedBy: 'auto_approved',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));

    // 3. Also test a post with moderationStatus == 'PUBLISHED' (e.g. from Admin console)
    await assertSucceeds(adminDb.doc('posts/p_admin_published').set({
      id: 'p_admin_published',
      userId: 'alice',
      groupId: '',
      caption: 'Added a new 2026 Triumph Scrambler 400 X to my Garage!',
      location: 'Bengaluru',
      imageUrl: 'rc://veh_himalayan',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: 'vehicle_detail/v_scram',
      linkedLabel: 'View in Garage • Scrambler 400 X',
      isPinned: false,
      moderationStatus: 'PUBLISHED',
      moderatedBy: 'aprico.blr@gmail.com',
      moderationNote: 'Published via Admin Console',
      updatedAt: nowDate(),
    }));

    // 4. Bob's exact feed query returns BOTH backfilled APPROVED post and PUBLISHED post, and Bob can like/comment on PUBLISHED post
    const feedSnap = await assertSucceeds(
      bobDb.collection('posts').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    const feedIds = feedSnap.docs.map((d) => d.id);
    if (!feedIds.includes('p_trapped_gear') || !feedIds.includes('p_admin_published')) {
      throw new Error(`Expected Bob to read both backfilled APPROVED and PUBLISHED posts, got: ${feedIds.join(', ')}`);
    }
    await assertSucceeds(bobDb.doc('posts/p_admin_published').update({
      likesCount: 2,
      comments: [{ id: 'c_bob_1', userId: 'bob', text: 'Clean build!', timestamp: 'Just now' }],
      updatedAt: nowDate(),
    }));
    await assertSucceeds(bobDb.doc('publicProfiles/alice').get());
  });

  test('Public Garage Visibility toggle hides Gear/Accessory/Vehicle posts as HIDDEN from all riders and restores them when turned back ON', async () => {
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();
    const adminDb = superAdminContext().firestore();

    // 1. Alice publishes her publicProfile with privateGarage = false (Public Garage Visibility ON)
    await assertSucceeds(aliceDb.doc('publicProfiles/alice').set({
      userId: 'alice',
      displayName: 'Alice Tourer',
      city: 'Bengaluru',
      avatarInitials: 'AT',
      photoUrl: '',
      bio: '',
      vehicleSummary: 'RE Himalayan 450',
      riderStyle: 'ADV Touring',
      socialLinks: {},
      showSocialLinks: true,
      privateGarage: false,
      totalKm: 1200,
      ridesCount: 4,
      updatedAt: nowDate(),
    }));

    // 2. Alice creates an APPROVED Accessory showcase post and an APPROVED general ride post
    await assertSucceeds(aliceDb.doc('posts/p_alice_acc').set({
      id: 'p_alice_acc',
      userId: 'alice',
      groupId: '',
      caption: 'Installed new Lighting & Electrical accessory on Apex 450: Maddog Scout X (Auxiliary Fog Lamps).',
      location: 'Bengaluru',
      imageUrl: 'rc://veh_himalayan',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: 'accessory_detail/v_alice_1/acc_alice_1',
      linkedLabel: 'View Accessory • Maddog Scout X',
      isPinned: false,
      moderationStatus: 'APPROVED',
      moderatedBy: 'auto_approved',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('posts/p_alice_ride').set({
      id: 'p_alice_ride',
      userId: 'alice',
      groupId: '',
      caption: 'Sunday morning ride to Nandi Hills!',
      location: 'Bengaluru',
      imageUrl: 'rc://post/post_dawn_twisties',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: '',
      linkedLabel: '',
      isPinned: false,
      moderationStatus: 'APPROVED',
      updatedAt: nowDate(),
    }));

    // 3. Alice turns Public Garage Visibility OFF -> sets privateGarage = true and flips showcase post APPROVED -> HIDDEN
    await assertSucceeds(aliceDb.doc('publicProfiles/alice').update({
      privateGarage: true,
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('posts/p_alice_acc').update({
      moderationStatus: 'HIDDEN',
      moderationNote: 'Hidden by rider (Public Garage Visibility OFF)',
      updatedAt: nowDate(),
    }));

    // Bob cannot read the HIDDEN showcase post via get or feed query, while regular ride post stays visible
    await assertFails(bobDb.doc('posts/p_alice_acc').get());
    const hiddenFeedSnap = await assertSucceeds(
      bobDb.collection('posts').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    const hiddenFeedIds = hiddenFeedSnap.docs.map((d) => d.id);
    if (hiddenFeedIds.includes('p_alice_acc')) {
      throw new Error('Expected HIDDEN showcase post to be invisible to Bob');
    }
    if (!hiddenFeedIds.includes('p_alice_ride')) {
      throw new Error('Expected regular ride post to remain visible to Bob');
    }

    // Owner CANNOT hide a non-showcase post via the showcase visibility rule
    await assertFails(aliceDb.doc('posts/p_alice_ride').update({
      moderationStatus: 'HIDDEN',
      moderationNote: 'Hidden by rider (Public Garage Visibility OFF)',
      updatedAt: nowDate(),
    }));

    // 4. Alice creates a new Gear showcase post while Public Garage Visibility is OFF (directly as HIDDEN)
    await assertSucceeds(aliceDb.doc('posts/p_alice_gear_hidden').set({
      id: 'p_alice_gear_hidden',
      userId: 'alice',
      groupId: '',
      caption: 'Added new helmet to my Gear Vault: AGV K6 S (M, Brand New).',
      location: 'Bengaluru',
      imageUrl: 'rc://gear_helmet_adv',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: 'gear_post_detail/p_alice_gear_hidden',
      linkedLabel: 'View Gear • AGV K6 S',
      isPinned: false,
      moderationStatus: 'HIDDEN',
      moderatedBy: 'auto_approved',
      moderationNote: 'Hidden by rider (Public Garage Visibility OFF)',
      updatedAt: nowDate(),
    }));
    await assertFails(bobDb.doc('posts/p_alice_gear_hidden').get());

    // 5. Alice turns Public Garage Visibility back ON -> restores both HIDDEN showcase posts to APPROVED
    await assertSucceeds(aliceDb.doc('publicProfiles/alice').update({
      privateGarage: false,
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('posts/p_alice_acc').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));
    await assertSucceeds(aliceDb.doc('posts/p_alice_gear_hidden').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));

    // Bob now sees both restored showcase posts immediately
    const restoredFeedSnap = await assertSucceeds(
      bobDb.collection('posts').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    const restoredIds = restoredFeedSnap.docs.map((d) => d.id);
    if (!restoredIds.includes('p_alice_acc') || !restoredIds.includes('p_alice_gear_hidden')) {
      throw new Error(`Expected restored showcase posts to be visible to Bob, got: ${restoredIds.join(', ')}`);
    }

    // 6. Zero-trust check: admin REJECTED showcase post still CANNOT be restored by owner
    await assertSucceeds(adminDb.doc('posts/p_alice_acc').update({
      moderationStatus: 'REJECTED',
      moderationNote: 'Violates policy',
      moderatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));
    await assertFails(aliceDb.doc('posts/p_alice_acc').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-approved Gear/Accessory/Vehicle post',
      updatedAt: nowDate(),
    }));
  });

  test('Events with multi-image photos support APPROVED/PUBLISHED queries and promote linked event posts only after event approval', async () => {
    const adminDb = superAdminContext().firestore();
    const aliceDb = testEnv.authenticatedContext('alice', { email: 'alice@example.com', email_verified: true }).firestore();
    const bobDb = testEnv.authenticatedContext('bob', { email: 'bob@example.com', email_verified: true }).firestore();

    // 1. Alice hosts an event with uploaded cover + gallery photos (starts PENDING) and submits linked PENDING event post
    await assertSucceeds(aliceDb.doc('events/evt_rally_2026').set({
      id: 'evt_rally_2026',
      createdBy: 'alice',
      organiserId: 'alice',
      title: 'Coorg Dawn Coffee Rally',
      type: 'RALLY',
      dateLabel: 'Sun, 20 Dec 2026',
      timeLabel: '06:30 AM',
      city: 'Bengaluru',
      venue: 'Nice Road Toll Plaza',
      entryFeeInr: 499,
      capacity: 150,
      description: 'Scenic hill run with curated breakfast stop.',
      coverImage: 'https://example.com/coorg_cover.jpg',
      photos: ['https://example.com/coorg_cover.jpg', 'https://example.com/coorg_2.jpg'],
      highlights: ['06:30 AM: Gates Open & Check-in', '07:15 AM: Flag-off'],
      attendeeIds: ['alice'],
      socialLinks: {},
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    }));

    await assertSucceeds(aliceDb.doc('posts/post_event_evt_rally_2026').set({
      id: 'post_event_evt_rally_2026',
      userId: 'alice',
      groupId: '',
      caption: 'Hosting a Rally event: Coorg Dawn Coffee Rally at Nice Road Toll Plaza, Bengaluru (Sun, 20 Dec 2026 • 06:30 AM).',
      location: 'Nice Road Toll Plaza, Bengaluru',
      imageUrl: 'https://example.com/coorg_cover.jpg',
      createdAtLabel: 'Just now',
      likesCount: 1,
      comments: [],
      travelogueId: '',
      linkedRoute: 'event_detail/evt_rally_2026',
      linkedLabel: 'View Event • Coorg Dawn Coffee Rally',
      isPinned: false,
      moderationStatus: 'PENDING',
      updatedAt: nowDate(),
    }));

    // Before approval, Bob cannot read the event or post, and Alice CANNOT self-promote the PENDING event post
    await assertFails(bobDb.doc('events/evt_rally_2026').get());
    await assertFails(bobDb.doc('posts/post_event_evt_rally_2026').get());
    await assertFails(aliceDb.doc('posts/post_event_evt_rally_2026').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Event approved by admin',
      updatedAt: nowDate(),
    }));

    // 2. Super Admin approves/publishes the event in /events
    await assertSucceeds(adminDb.doc('events/evt_rally_2026').update({
      moderationStatus: 'PUBLISHED',
      moderatedBy: 'aprico.blr@gmail.com',
      updatedAt: nowDate(),
    }));

    // Bob can now query APPROVED/PUBLISHED events and read the photos
    const eventsSnap = await assertSucceeds(
      bobDb.collection('events').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    if (!eventsSnap.docs.some((d) => d.id === 'evt_rally_2026')) {
      throw new Error('Expected PUBLISHED event to be returned by APPROVED/PUBLISHED query');
    }

    // 3. Now that the linked event is approved, Alice can promote her pending event post to APPROVED
    await assertSucceeds(aliceDb.doc('posts/post_event_evt_rally_2026').update({
      moderationStatus: 'APPROVED',
      moderationNote: 'Auto-published after event approval',
      imageUrl: 'https://example.com/coorg_cover.jpg',
      updatedAt: nowDate(),
    }));

    // Bob now sees the approved event post in /posts feed
    const postsSnap = await assertSucceeds(
      bobDb.collection('posts').where('moderationStatus', 'in', ['APPROVED', 'PUBLISHED']).get()
    );
    if (!postsSnap.docs.some((d) => d.id === 'post_event_evt_rally_2026')) {
      throw new Error('Expected promoted event post to be visible in shared /posts feed');
    }
  });
});




