import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.js';
import { Button, Input, Alert } from '../components/common/index.js';
import { Sparkles, Mail, Lock, ArrowRight } from 'lucide-react';

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  // Determine redirection target if user came from a protected route
  const from = (location.state as { from?: { pathname?: string } })?.from?.pathname || '/dashboard';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!email.trim() || !password.trim()) {
      setError('Please enter both your email address and password.');
      return;
    }

    setIsLoading(true);
    try {
      await login({ email: email.trim(), password });
      navigate(from, { replace: true });
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      const msg =
        axiosError.response?.data?.message ||
        'Invalid email or password. Please verify your credentials and try again.';
      setError(msg);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#FAFAFA] text-zinc-900 flex flex-col justify-center py-12 px-4 sm:px-6 lg:px-8 select-none">
      <div className="sm:mx-auto sm:w-full sm:max-w-md text-center">
        <div className="inline-flex items-center justify-center w-9 h-9 rounded-lg bg-zinc-900 text-white shadow-subtle mb-3">
          <Sparkles className="w-4 h-4 fill-white text-white" />
        </div>
        <h2 className="text-xl font-bold text-zinc-900 tracking-tight">JobPilot</h2>
        <p className="mt-1 text-xs text-zinc-500 font-normal">
          Placement Intelligence & Career Operating System
        </p>
      </div>

      <div className="mt-6 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="p-6 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)]">
          <div className="mb-4">
            <h3 className="text-sm font-semibold text-zinc-900 tracking-tight">
              Sign in to your account
            </h3>
            <p className="text-xs text-zinc-500 mt-0.5">
              Enter your candidate credentials to access your pipeline.
            </p>
          </div>

          {error && (
            <Alert variant="error" className="mb-4" onClose={() => setError(null)}>
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
            <Input
              label="Email Address"
              type="email"
              placeholder="candidate@example.com"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              leftIcon={<Mail className="w-3.5 h-3.5 text-zinc-400" />}
              autoComplete="email"
            />

            <Input
              label="Password"
              type="password"
              placeholder="••••••••"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              leftIcon={<Lock className="w-3.5 h-3.5 text-zinc-400" />}
              autoComplete="current-password"
            />

            <Button
              type="submit"
              variant="primary"
              size="md"
              className="w-full mt-2 font-medium"
              isLoading={isLoading}
              rightIcon={<ArrowRight className="w-3.5 h-3.5" />}
            >
              Sign In
            </Button>
          </form>

          <div className="mt-5 text-center border-t border-zinc-100 pt-3.5">
            <p className="text-xs text-zinc-500">
              Don&apos;t have an account?{' '}
              <Link
                to="/register"
                className="font-medium text-zinc-900 hover:underline transition-colors"
              >
                Create an account
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};
