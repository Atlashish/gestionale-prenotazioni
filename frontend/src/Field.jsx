import { cloneElement, useId } from 'react';

/** A label, its control and the error that belongs to it. */
export default function Field({ label, hint, error, children }) {
  const id = useId();
  const noteId = `${id}-note`;
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {cloneElement(children, { id, 'aria-invalid': error ? true : undefined, 'aria-describedby': error || hint ? noteId : undefined })}
      {(error || hint) && <p id={noteId} className={error ? 'field-error' : 'field-hint'}>{error ?? hint}</p>}
    </div>
  );
}
