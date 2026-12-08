import { useEffect, useRef, useState } from 'react';
import LoginForm from './LoginForm.jsx';
import './LoginModal.css';

export default function LoginModal({ initiallyOpen = false }) {
  const [open, setOpen] = useState(initiallyOpen);
  const [closing, setClosing] = useState(false);
  const modal = useRef(null);
  const trigger = useRef(null);
  const startedOutside = useRef(false);

  useEffect(() => {
    if (!open) return;

    const dialog = modal.current;
    const previousOverflow = document.documentElement.style.overflow;
    document.documentElement.style.overflow = 'hidden';
    dialog.showModal();
    dialog.querySelector('input')?.focus();
    const opener = trigger.current;

    return () => {
      dialog.close();
      document.documentElement.style.overflow = previousOverflow;
      opener?.focus();
    };
  }, [open]);

  useEffect(() => {
    if (!closing) return;

    const animations = modal.current.getAnimations();
    let active = true;
    Promise.allSettled(animations.map(animation => animation.finished)).then(() => {
      if (active) {
        setOpen(false);
        setClosing(false);
      }
    });
    return () => { active = false; };
  }, [closing]);

  function close() {
    setClosing(true);
  }

  return (
    <>
      <button
        className="portal-login-link"
        type="button"
        ref={trigger}
        aria-haspopup="dialog"
        onClick={() => setOpen(true)}
      >
        Logga in
      </button>
      <dialog
        className="login-modal"
        ref={modal}
        aria-labelledby="login-modal-title"
        data-closing={closing}
        onCancel={event => {
          event.preventDefault();
          close();
        }}
        onPointerDown={event => {
          startedOutside.current = event.target === event.currentTarget;
        }}
        onClick={event => {
          if (startedOutside.current && event.target === event.currentTarget) close();
          startedOutside.current = false;
        }}
      >
        <div className="login-modal-content" inert={closing}>
          <div className="login-modal-heading">
            <h2 id="login-modal-title">Logga in</h2>
            <button type="button" className="login-modal-close" aria-label="Stäng inloggningen" onClick={close}>
              <span aria-hidden="true">×</span>
            </button>
          </div>
          {open && <LoginForm closing={closing} />}
        </div>
      </dialog>
    </>
  );
}
