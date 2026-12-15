import {
  createUserWithEmailAndPassword,
  GoogleAuthProvider,
  sendEmailVerification,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut as firebaseSignOut,
  updateProfile,
} from 'firebase/auth';
import { FirebaseError } from 'firebase/app';
import { getClientAuth } from '@/lib/firebase';
import { apiFetch } from '@/api/client';
import type { FacultyRequestInput } from '@/api/types';

export async function signIn(email: string, password: string) {
  await signInWithEmailAndPassword(getClientAuth(), email.trim(), password);
}

export async function signInWithGoogle() {
  const provider = new GoogleAuthProvider();
  // A hint for the account picker only; the API decides access, not this.
  provider.setCustomParameters({ hd: 'ufl.edu' });
  await signInWithPopup(getClientAuth(), provider);
}

export type SignUpInput = {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  /** Present for faculty sign-ups: creates a request an admin must approve. */
  facultyRequest?: FacultyRequestInput;
};

/**
 * Creates the Firebase account, then the API account (on first request),
 * saves the name, and files the faculty request if one was asked for.
 */
export async function signUp(input: SignUpInput) {
  const auth = getClientAuth();
  const { user } = await createUserWithEmailAndPassword(
    auth,
    input.email.trim(),
    input.password
  );
  await updateProfile(user, {
    displayName: `${input.firstName.trim()} ${input.lastName.trim()}`,
  });
  sendEmailVerification(user).catch(() => {
    /* best-effort; the user can sign in without verifying */
  });

  await apiFetch('/me', {
    method: 'PATCH',
    body: JSON.stringify({
      firstName: input.firstName.trim(),
      lastName: input.lastName.trim(),
    }),
  });
  if (input.facultyRequest) {
    await apiFetch('/me/faculty-request', {
      method: 'POST',
      body: JSON.stringify(input.facultyRequest),
    });
  }
}

export async function resetPassword(email: string) {
  await sendPasswordResetEmail(getClientAuth(), email.trim());
}

export async function signOut() {
  await firebaseSignOut(getClientAuth());
}

/** Firebase error codes -> messages people can act on. */
export function authErrorMessage(err: unknown): string {
  if (err instanceof FirebaseError) {
    switch (err.code) {
      case 'auth/invalid-credential':
      case 'auth/wrong-password':
      case 'auth/user-not-found':
        return 'Incorrect email or password.';
      case 'auth/email-already-in-use':
        return 'An account with this email already exists. Try signing in.';
      case 'auth/weak-password':
        return 'Password must be at least 6 characters.';
      case 'auth/invalid-email':
        return 'Enter a valid email address.';
      case 'auth/too-many-requests':
        return 'Too many attempts. Wait a moment and try again.';
      case 'auth/popup-closed-by-user':
        return 'Sign-in was cancelled.';
      default:
        return err.message;
    }
  }
  return err instanceof Error ? err.message : 'Something went wrong.';
}
