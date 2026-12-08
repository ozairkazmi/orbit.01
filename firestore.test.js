const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} = require('@firebase/rules-unit-testing');
const firebase = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/app');
require('/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/firestore');

const { serverTimestamp, increment } = firebase.firestore.FieldValue;

const PROJECT_ID = 'gen-lang-client-0708801683';
let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function aliceCtx() {
  return testEnv.authenticatedContext('alice_uid', {
    email: 'alice@example.com',
    email_verified: true,
  });
}

function bobCtx() {
  return testEnv.authenticatedContext('bob_uid', {
    email: 'bob@example.com',
    email_verified: true,
  });
}

function spoofedAdminCtx() {
  return testEnv.authenticatedContext('spoof_uid', {
    email: 'ozairkazmi41.12@gmail.com',
    email_verified: false,
  });
}

function realAdminCtx() {
  return testEnv.authenticatedContext('admin_uid', {
    email: 'ozairkazmi41.12@gmail.com',
    email_verified: true,
  });
}

function unauthCtx() {
  return testEnv.unauthenticatedContext();
}

async function seedProfile(db, uid, username, displayName) {
  await assertSucceeds(
    db.collection('usernames').doc(username).set({
      userId: uid,
      username,
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    db.collection('public_profiles').doc(uid).set({
      userId: uid,
      username,
      displayName,
      bio: 'Exploring Orbit',
      interests: ['Technology', 'Design'],
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      showLikesPublicly: false,
      privateAccount: false,
      deactivated: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    db.collection('user_settings').doc(uid).set({
      userId: uid,
      email: `${username}@example.com`,
      notifyMentions: true,
      notifyFollows: true,
      notifyLikesComments: true,
      notifyWorldActivity: true,
      themeMode: 'system',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
}

test('unauthenticated users are denied reads and writes across all collections', async () => {
  const unauthDb = unauthCtx().firestore();
  await assertFails(unauthDb.collection('public_profiles').doc('alice_uid').get());
  await assertFails(unauthDb.collection('posts').where('visibility', '==', 'public').get());
  await assertFails(unauthDb.collection('posts').doc('p1').set({ text: 'anon' }));
  await assertFails(unauthDb.collection('worlds').doc('w1').get());
});

test('profiles, unique usernames, @DocumentId id rejection, and owner-only settings', async () => {
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();

  await seedProfile(aliceDb, 'alice_uid', 'alice_orbit', 'Alice Nova');
  await seedProfile(bobDb, 'bob_uid', 'bob_builder', 'Bob Ray');

  // Bob cannot steal Alice's claimed username
  await assertFails(
    bobDb.collection('usernames').doc('alice_orbit').set({
      userId: 'bob_uid',
      username: 'alice_orbit',
      createdAt: serverTimestamp(),
    })
  );

  // @DocumentId 'id' inside document body is rejected
  await assertFails(
    bobDb.collection('public_profiles').doc('bob_bad').set({
      id: 'bob_bad',
      userId: 'bob_bad',
      username: 'bob_bad',
      displayName: 'Bad',
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      showLikesPublicly: false,
      privateAccount: false,
      deactivated: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob cannot read or write Alice's private user_settings (PII email)
  await assertFails(bobDb.collection('user_settings').doc('alice_uid').get());
  await assertFails(
    bobDb.collection('user_settings').doc('alice_uid').update({
      themeMode: 'dark',
      updatedAt: serverTimestamp(),
    })
  );

  // Filtered list query succeeds, unfiltered list query fails
  await assertSucceeds(
    bobDb.collection('public_profiles').where('deactivated', '==', false).limit(20).get()
  );
  await assertFails(bobDb.collection('public_profiles').get());

  // Follow flow updates counts by +1 and writes deterministic notification
  await assertSucceeds(
    bobDb.collection('users').doc('bob_uid').collection('following').doc('alice_uid').set({
      targetUserId: 'alice_uid',
      targetUsername: 'alice_orbit',
      targetDisplayName: 'Alice Nova',
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('public_profiles').doc('alice_uid').update({
      followersCount: increment(1),
      updatedAt: serverTimestamp(),
    })
  );
  // Follower cannot spoof followersCount + 10
  await assertFails(
    bobDb.collection('public_profiles').doc('alice_uid').update({
      followersCount: increment(10),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('users').doc('alice_uid').collection('notifications').doc('follow_bob_uid').set({
      recipientId: 'alice_uid',
      actorId: 'bob_uid',
      actorUsername: 'bob_builder',
      actorDisplayName: 'Bob Ray',
      type: 'follow',
      targetId: 'bob_uid',
      message: '@bob_builder started following your orbit',
      read: false,
      createdAt: serverTimestamp(),
    })
  );
  // Bob cannot read Alice's notifications
  await assertFails(bobDb.collection('users').doc('alice_uid').collection('notifications').get());
  // Alice can read & mark her notification read
  await assertSucceeds(aliceDb.collection('users').doc('alice_uid').collection('notifications').get());
  await assertSucceeds(
    aliceDb.collection('users').doc('alice_uid').collection('notifications').doc('follow_bob_uid').update({
      read: true,
    })
  );
});

test('posts, likes, comments, and single-vote polls', async () => {
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();

  await assertSucceeds(
    aliceDb.collection('posts').doc('post_poll_1').set({
      authorId: 'alice_uid',
      authorUsername: 'alice_orbit',
      authorDisplayName: 'Alice Nova',
      postType: 'poll',
      text: 'Which Orbit feature do you love most?',
      visibility: 'public',
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      pollQuestion: 'Favorite space?',
      pollOptions: ['Worlds', 'Circles', 'Open Loops'],
      pollVoteCounts: [0, 0, 0],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Filtered vs unfiltered post queries
  await assertSucceeds(
    bobDb.collection('posts').where('visibility', '==', 'public').limit(20).get()
  );
  await assertFails(bobDb.collection('posts').get());

  // Bob likes Alice's post
  await assertSucceeds(
    bobDb.collection('posts').doc('post_poll_1').collection('likes').doc('bob_uid').set({
      userId: 'bob_uid',
      postId: 'post_poll_1',
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('posts').doc('post_poll_1').update({
      likesCount: increment(1),
      updatedAt: serverTimestamp(),
    })
  );

  // Bob comments on Alice's post
  await assertSucceeds(
    bobDb.collection('posts').doc('post_poll_1').collection('comments').doc('c1').set({
      postId: 'post_poll_1',
      authorId: 'bob_uid',
      authorUsername: 'bob_builder',
      authorDisplayName: 'Bob Ray',
      text: 'Worlds branching is awesome!',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection('posts').doc('post_poll_1').collection('comments').where('postId', '==', 'post_poll_1').get()
  );

  // Bob votes once on poll; second update/change fails
  await assertSucceeds(
    bobDb.collection('posts').doc('post_poll_1').collection('poll_votes').doc('bob_uid').set({
      userId: 'bob_uid',
      postId: 'post_poll_1',
      optionIndex: 0,
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection('posts').doc('post_poll_1').collection('poll_votes').doc('bob_uid').set({
      userId: 'bob_uid',
      postId: 'post_poll_1',
      optionIndex: 1,
      createdAt: serverTimestamp(),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection('posts').doc('post_poll_1').delete());
});

test('Orbit Worlds, Branched Topics, Branches, and parent exists() enforcement', async () => {
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();

  // Orphan topic referencing nonexistent World fails
  await assertFails(
    aliceDb.collection('world_topics').doc('orphan_topic').set({
      worldId: 'missing_world',
      worldName: 'Missing',
      title: 'Orphan Topic',
      summary: 'No parent',
      creatorId: 'alice_uid',
      creatorUsername: 'alice_orbit',
      branchesCount: 0,
      contributionsCount: 0,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Valid World -> Topic -> Branch -> Contribution flow
  await assertSucceeds(
    aliceDb.collection('worlds').doc('edu_world').set({
      name: 'Education World',
      description: 'Future of learning',
      category: 'Education',
      coverKey: 'tech_banner',
      creatorId: 'alice_uid',
      membersCount: 1,
      topicsCount: 0,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection('world_topics').doc('ai_edu_topic').set({
      worldId: 'edu_world',
      worldName: 'Education World',
      title: 'Will AI change education?',
      summary: 'Exploring connected perspectives.',
      creatorId: 'alice_uid',
      creatorUsername: 'alice_orbit',
      branchesCount: 0,
      contributionsCount: 0,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('topic_branches').doc('branch_support').set({
      topicId: 'ai_edu_topic',
      worldId: 'edu_world',
      stanceTitle: 'AI should support teachers',
      description: 'Frees educators for deeper mentorship.',
      accentType: 'support',
      creatorId: 'bob_uid',
      creatorUsername: 'bob_builder',
      votesCount: 0,
      contributionsCount: 0,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection('branch_contributions').doc('contrib_1').set({
      branchId: 'branch_support',
      topicId: 'ai_edu_topic',
      worldId: 'edu_world',
      authorId: 'alice_uid',
      authorUsername: 'alice_orbit',
      authorDisplayName: 'Alice Nova',
      content: 'Automated feedback saves hours every week.',
      upvotesCount: 0,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test('Circles moderation and Open Loops collaborative contributions', async () => {
  const aliceDb = aliceCtx().firestore();
  const bobDb = bobCtx().firestore();

  await assertSucceeds(
    aliceDb.collection('circles').doc('c_founders').set({
      name: 'Startup Founders',
      description: 'Builders sharing lessons.',
      category: 'Business',
      coverKey: 'circle_banner',
      rules: ['Be constructive'],
      creatorId: 'alice_uid',
      creatorUsername: 'alice_orbit',
      moderatorIds: ['alice_uid'],
      privateCircle: false,
      membersCount: 1,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('circles').doc('c_founders').collection('members').doc('bob_uid').set({
      circleId: 'c_founders',
      userId: 'bob_uid',
      username: 'bob_builder',
      displayName: 'Bob Ray',
      role: 'member',
      status: 'active',
      createdAt: serverTimestamp(),
    })
  );
  // Bob (non-owner) cannot promote himself to moderator
  await assertFails(
    bobDb.collection('circles').doc('c_founders').collection('members').doc('bob_uid').update({
      role: 'moderator',
      status: 'active',
    })
  );
  // Alice (owner) can promote Bob
  await assertSucceeds(
    aliceDb.collection('circles').doc('c_founders').collection('members').doc('bob_uid').update({
      role: 'moderator',
      status: 'active',
    })
  );

  // Open Loops
  await assertSucceeds(
    aliceDb.collection('open_loops').doc('loop_1').set({
      title: 'Design the next-gen classroom',
      prompt: 'Add one physical or digital ritual.',
      creatorId: 'alice_uid',
      creatorUsername: 'alice_orbit',
      creatorDisplayName: 'Alice Nova',
      invitedUsernames: ['bob_builder'],
      contributorsCount: 1,
      contributionsCount: 0,
      followersCount: 1,
      visibility: 'public',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('open_loops').doc('loop_1').collection('contributions').doc('lc_1').set({
      loopId: 'loop_1',
      authorId: 'bob_uid',
      authorUsername: 'bob_builder',
      authorDisplayName: 'Bob Ray',
      content: 'Start every week with a 10-minute demo circle.',
      votesCount: 0,
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection('open_loops').doc('loop_1').update({
      contributionsCount: increment(1),
      contributorsCount: increment(1),
      updatedAt: serverTimestamp(),
    })
  );
});

test('Safety reports and admin email_verified spoofing protection', async () => {
  const aliceDb = aliceCtx().firestore();
  const spoofDb = spoofedAdminCtx().firestore();
  const adminDb = realAdminCtx().firestore();

  await assertSucceeds(
    aliceDb.collection('posts').doc('flagged_post').set({
      authorId: 'alice_uid',
      authorUsername: 'alice_orbit',
      authorDisplayName: 'Alice Nova',
      postType: 'text',
      text: 'Flagged example',
      visibility: 'public',
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection('reports').doc('rep_1').set({
      reporterId: 'alice_uid',
      targetType: 'post',
      targetId: 'flagged_post',
      reason: 'Spam',
      details: 'Test report',
      status: 'pending',
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Unverified admin email MUST fail
  await assertFails(spoofDb.collection('reports').get());
  await assertFails(
    spoofDb.collection('reports').doc('rep_1').update({
      status: 'resolved',
      reviewedBy: 'spoof_uid',
      updatedAt: serverTimestamp(),
    })
  );

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection('reports').get());
  await assertSucceeds(
    adminDb.collection('reports').doc('rep_1').update({
      status: 'resolved',
      reviewedBy: 'admin_uid',
      updatedAt: serverTimestamp(),
    })
  );
});
