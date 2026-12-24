import React, { FormEvent, useState } from 'react';
import { Button, Field, Notice } from '../components/Ui';
import { tokenStore } from '../services/apiClient';
import { healthApi } from '../services/healthApi';
import type { Role, User } from '../types/api';

export function LoginPage({ onLogin }: { onLogin: (user: User) => void }) {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Exclude<Role, 'ADMIN'>>('ASHA');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      const response =
        mode === 'login'
          ? await healthApi.login(email.trim(), password)
          : await healthApi.register(name.trim(), email.trim(), password, role);
      tokenStore.set(response.accessToken);
      onLogin(response.user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Authentication failed.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login">
      <section className="login-intro">
        <div className="brand-mark">SIH</div>
        <p className="eyebrow">PUBLIC HEALTHCARE OPERATIONS</p>
        <h1>Rural care coordination, built around a verified clinical workflow.</h1>
        <p className="login-copy">
          Role-based operations workspace connecting ASHA workers, doctors, and administrators across triage,
          condition capture, specialist routing, referrals, treatment, and follow-up.
        </p>
        <ul className="login-points">
          <li>Normal flow: Triage → Condition → Doctor Review → Referral → Treatment → Closure</li>
          <li>Special flow: P1/P2/P3 prioritisation → Specialist queue → Treatment → Closure</li>
          <li>Stateless JWT security with role-enforced API access</li>
        </ul>
      </section>

      <section className="login-panel">
        <div className="auth-card">
          <div className="auth-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'login'}
              className={mode === 'login' ? 'active' : ''}
              onClick={() => {
                setMode('login');
                setError('');
              }}
            >
              Sign in
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'register'}
              className={mode === 'register' ? 'active' : ''}
              onClick={() => {
                setMode('register');
                setError('');
              }}
            >
              Register account
            </button>
          </div>

          <h2>{mode === 'login' ? 'Sign in to workspace' : 'Create staff account'}</h2>
          <p className="muted">
            {mode === 'login'
              ? 'Use your SIH Healthcare Platform credentials.'
              : 'Public registration is limited to ASHA and DOCTOR roles. Admin accounts must be provisioned internally.'}
          </p>

          <form onSubmit={submit}>
            {mode === 'register' && (
              <Field label="Full name">
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Sunita Devi"
                  maxLength={160}
                  required
                />
              </Field>
            )}
            <Field label="Email address">
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@hospital.org"
                autoComplete="email"
                required
              />
            </Field>
            <Field
              label="Password"
              hint={mode === 'register' ? 'Minimum 12 characters required.' : undefined}
            >
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                minLength={mode === 'register' ? 12 : undefined}
                required
              />
            </Field>
            {mode === 'register' && (
              <Field label="Role">
                <select value={role} onChange={(e) => setRole(e.target.value as Exclude<Role, 'ADMIN'>)}>
                  <option value="ASHA">ASHA Worker</option>
                  <option value="DOCTOR">Doctor</option>
                </select>
              </Field>
            )}
            <Notice error={error} />
            <Button disabled={busy} className="full-width">
              {busy
                ? mode === 'login'
                  ? 'Signing in…'
                  : 'Creating account…'
                : mode === 'login'
                  ? 'Sign in'
                  : 'Create account'}
            </Button>
          </form>
        </div>
      </section>
    </main>
  );
}
