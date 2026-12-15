import { FirebaseApp, getApps, initializeApp } from 'firebase/app';
import { Auth, GoogleAuthProvider, getAuth, signInWithPopup, signOut } from 'firebase/auth';
import {
  Firestore,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from 'firebase/firestore';

export const SHARED_PROJECT_ID = 'gen-lang-client-0002689836';
export const SHARED_DATABASE_ID =
  import.meta.env.VITE_FIREBASE_DATABASE_ID ||
  'ai-studio-android-goalflow-a5db57c0-f0f1-41db-a978-203d041fb86a';

const apiKey = (import.meta.env.VITE_FIREBASE_API_KEY || '').trim();
const appId = (import.meta.env.VITE_FIREBASE_APP_ID || '').trim();

export const isFirebaseWebConfigured =
  apiKey.length > 0 &&
  !apiKey.startsWith('YOUR_') &&
  appId.length > 0 &&
  !appId.startsWith('YOUR_');

let cachedApp: FirebaseApp | null = null;
let cachedAuth: Auth | null = null;
let cachedDb: Firestore | null = null;

export function getWebFirebase(): { app: FirebaseApp; auth: Auth; db: Firestore } | null {
  if (!isFirebaseWebConfigured) return null;
  if (cachedApp && cachedAuth && cachedDb) {
    return { app: cachedApp, auth: cachedAuth, db: cachedDb };
  }

  const firebaseConfig = {
    apiKey,
    authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || `${SHARED_PROJECT_ID}.firebaseapp.com`,
    projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || SHARED_PROJECT_ID,
    storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || `${SHARED_PROJECT_ID}.firebasestorage.app`,
    messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '522388784873',
    appId,
  };

  cachedApp = getApps()[0] ?? initializeApp(firebaseConfig);
  cachedAuth = getAuth(cachedApp);
  try {
    cachedDb = initializeFirestore(
      cachedApp,
      {
        localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }),
      },
      SHARED_DATABASE_ID
    );
  } catch {
    cachedDb = initializeFirestore(cachedApp, {}, SHARED_DATABASE_ID);
  }
  return { app: cachedApp, auth: cachedAuth, db: cachedDb };
}

export async function signInWithGoogleWeb(): Promise<void> {
  const fb = getWebFirebase();
  if (!fb) {
    throw new Error('Firebase Web config missing. Copy web/.env.example to web/.env with your Web App ID and API key.');
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  await signInWithPopup(fb.auth, provider);
}

export async function signOutWeb(): Promise<void> {
  const fb = getWebFirebase();
  if (fb) {
    await signOut(fb.auth);
  }
}
