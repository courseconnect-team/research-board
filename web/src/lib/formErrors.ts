import type { FieldValues, Path, UseFormSetError } from 'react-hook-form';
import { ApiError } from '@/api/client';

/**
 * Puts the API's per-field validation messages (ProblemDetail `errors`) on
 * the matching form fields. Returns the message to show for anything else.
 */
export function applyServerErrors<T extends FieldValues>(
  err: unknown,
  setError: UseFormSetError<T>,
  fields: readonly Path<T>[]
): string {
  if (err instanceof ApiError) {
    const errors = err.problem.errors as Record<string, string> | undefined;
    if (errors) {
      let unmatched = false;
      for (const [field, message] of Object.entries(errors)) {
        if ((fields as readonly string[]).includes(field)) {
          setError(field as Path<T>, { type: 'server', message });
        } else {
          unmatched = true;
        }
      }
      return unmatched ? err.message : 'Please fix the highlighted fields.';
    }
    return err.message;
  }
  return err instanceof Error ? err.message : 'Something went wrong. Please try again.';
}

export function errorCode(err: unknown): string | undefined {
  return err instanceof ApiError ? (err.problem.code as string | undefined) : undefined;
}
