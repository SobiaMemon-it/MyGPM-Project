
import { FormEvent, useState } from 'react';
import {
  Loader2,
  LockKeyhole,
  Mail,
  ShieldCheck,
  ArrowRight
} from 'lucide-react';
import { supabase } from '../lib/supabase';

interface LoginPageProps {
  onAuthenticated: () => Promise<void>;
}

export function LoginPage({ onAuthenticated }: LoginPageProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError('');

    const { error: signInError } =
      await supabase.auth.signInWithPassword({
        email: email.trim().toLowerCase(),
        password
      });

    if (signInError) {
      setError(signInError.message);
      setLoading(false);
      return;
    }

    try {
      await onAuthenticated();
    } catch (cause) {
      await supabase.auth.signOut();
      setError(
        cause instanceof Error
          ? cause.message
          : 'This account cannot access the staff portal.'
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="min-h-screen bg-[#f4f6fa] flex items-center justify-center p-5 sm:p-8">
      <section className="grid w-full max-w-5xl overflow-hidden rounded-xl border border-slate-200 bg-white shadow-[0_12px_45px_rgba(15,23,42,0.07)] lg:grid-cols-[0.88fr_1.12fr]">

        {/* College identity panel */}
        <div className="relative flex flex-col justify-between overflow-hidden bg-[#2449a5] p-7 text-white sm:p-10 lg:min-h-[590px]">
          <div className="absolute -right-20 top-36 h-64 w-64 rounded-full border border-white/10" />
          <div className="absolute -right-10 top-46 h-44 w-44 rounded-full border border-white/10" />

          <div className="relative">
            <div className="flex items-center gap-4">
              <div className="flex h-[76px] w-[76px] shrink-0 items-center justify-center rounded-lg bg-white p-1.5">
                <img
                  src="/gpm-logo.png"
                  alt="Government Polytechnic Mumbai logo"
                  className="h-full w-full object-contain"
                />
              </div>

              <div>
                <p className="text-sm font-bold uppercase tracking-wide leading-5">
                  Government Polytechnic
                </p>
                <p className="mt-1 text-sm text-blue-100">
                  Mumbai
                </p>
                <div className="mt-2 h-0.5 w-10 bg-blue-200" />
              </div>
            </div>
          </div>

          <div className="relative my-12 lg:my-0">
            <p className="mb-4 text-xs font-semibold uppercase tracking-[0.18em] text-blue-200">
              Faculty and administration
            </p>

            <h1 className="max-w-sm text-3xl font-semibold leading-tight tracking-tight sm:text-4xl">
              Academic management, in one place.
            </h1>

            <p className="mt-5 max-w-sm text-sm leading-7 text-blue-100">
              Access student records, attendance reports, classroom
              information and academic activities through the MyGPM portal.
            </p>

            <div className="mt-8 flex items-center gap-3 border-t border-white/15 pt-5">
              <ShieldCheck className="h-5 w-5 shrink-0 text-blue-200" />
              <p className="text-sm text-blue-100">
                Authorised staff access only
              </p>
            </div>
          </div>

          <p className="relative text-xs text-blue-200">
            MyGPM · Government Polytechnic Mumbai
          </p>
        </div>

        {/* Login panel */}
        <div className="flex flex-col justify-center px-6 py-10 sm:px-12 sm:py-12 lg:px-14">
          <div className="mb-9">
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-[#3159b7]">
              Staff portal
            </p>

            <h2 className="mt-3 text-3xl font-semibold tracking-tight text-slate-900">
              Sign in
            </h2>

            <p className="mt-2 text-sm leading-6 text-slate-500">
              Enter the credentials associated with your provisioned account.
            </p>
          </div>

          <form onSubmit={submit} className="space-y-5">
            <label className="block">
              <span className="mb-2 block text-sm font-medium text-slate-700">
                Email address
              </span>

              <div className="flex h-12 items-center gap-3 rounded-lg border border-slate-300 bg-white px-3.5 transition focus-within:border-blue-600 focus-within:ring-2 focus-within:ring-blue-600/10">
                <Mail className="h-[18px] w-[18px] shrink-0 text-slate-400" />

                <input
                  required
                  type="email"
                  autoComplete="username"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  className="h-full min-w-0 flex-1 bg-transparent text-sm text-slate-900 outline-none placeholder:text-slate-400"
                  placeholder="Enter your college email"
                />
              </div>
            </label>

            <label className="block">
              <span className="mb-2 block text-sm font-medium text-slate-700">
                Password
              </span>

              <div className="flex h-12 items-center gap-3 rounded-lg border border-slate-300 bg-white px-3.5 transition focus-within:border-blue-600 focus-within:ring-2 focus-within:ring-blue-600/10">
                <LockKeyhole className="h-[18px] w-[18px] shrink-0 text-slate-400" />

                <input
                  required
                  type="password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  className="h-full min-w-0 flex-1 bg-transparent text-sm text-slate-900 outline-none placeholder:text-slate-400"
                  placeholder="Enter your password"
                />
              </div>
            </label>

            {error && (
              <div
                role="alert"
                className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
              >
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="flex h-12 w-full items-center justify-center gap-2 rounded-lg bg-[#3159b7] px-4 text-sm font-semibold text-white transition hover:bg-[#2449a5] focus:outline-none focus:ring-4 focus:ring-blue-600/20 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Signing in...
                </>
              ) : (
                <>
                  Sign in to MyGPM
                  <ArrowRight className="h-4 w-4" />
                </>
              )}
            </button>
          </form>

          <div className="mt-7 flex items-start gap-3 border-t border-slate-200 pt-5">
            <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-[#3159b7]" />

            <div>
              <p className="text-sm font-medium text-slate-800">
                Secure staff access
              </p>
              <p className="mt-1 text-xs leading-5 text-slate-500">
                Access is restricted to authenticated accounts authorised
                for the teacher or administrator portal.
              </p>
            </div>
          </div>

          <p className="mt-9 text-center text-xs text-slate-400">
            MyGPM · Government Polytechnic Mumbai
          </p>
        </div>
      </section>
    </main>
  );
}
