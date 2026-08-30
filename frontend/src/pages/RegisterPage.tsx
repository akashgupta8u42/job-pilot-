import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext.js';
import { Button, Input, Alert } from '../components/common/index.js';
import { Sparkles, Mail, Lock, User, ArrowRight } from 'lucide-react';

export const RegisterPage: React.FC = () => {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!firstName.trim() || !lastName.trim() || !email.trim() || !password.trim()) {
      setError('All fields are required.');
      return;
    }

    if (password.length < 8) {
      setError('Password must be at least 8 characters long.');
      return;
    }

    setIsLoading(true);
    try {
      await register({
        firstName: firstName.trim(),
        lastName: lastName.trim(),
        email: email.trim(),
        password,
      });
      navigate('/dashboard', { replace: true });
    } catch (err: unknown) {
      const axiosError = err as { response?: { data?: { message?: string } } };
      const msg =
        axiosError.response?.data?.message ||
        'Registration failed. This email may already be registered.';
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
        <h2 className="text-xl font-bold text-zinc-900 tracking-tight">Create Account</h2>
        <p className="mt-1 text-xs text-zinc-500 font-normal">
          Get started with your placement intelligence workspace
        </p>
      </div>

      <div className="mt-6 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="p-6 bg-white rounded-lg border border-zinc-200/80 shadow-[0_1px_2px_rgba(0,0,0,0.04)]">
          <div className="mb-4">
            <h3 className="text-sm font-semibold text-zinc-900 tracking-tight">
              Register for JobPilot
            </h3>
            <p className="text-xs text-zinc-500 mt-0.5">
              Enter your information to initialize your candidate profile.
            </p>
          </div>

          {error && (
            <Alert variant="error" className="mb-4" onClose={() => setError(null)}>
              {error}
            </Alert>
          )}

          <form onSubmit={handleSubmit} noValidate className="space-y-3.5">
            <div className="grid grid-cols-2 gap-3">
              <Input
                label="First Name"
                type="text"
                placeholder="Alex"
                required
                value={firstName}
                onChange={(e) => setFirstName(e.target.value)}
                leftIcon={<User className="w-3.5 h-3.5 text-zinc-400" />}
                autoComplete="given-name"
              />
              <Input
                label="Last Name"
                type="text"
                placeholder="Rivera"
                required
                value={lastName}
                onChange={(e) => setLastName(e.target.value)}
                autoComplete="family-name"
              />
            </div>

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
              placeholder="Min 8 characters"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              leftIcon={<Lock className="w-3.5 h-3.5 text-zinc-400" />}
              helperText="Must be at least 8 characters"
              autoComplete="new-password"
            />

            <Button
              type="submit"
              variant="primary"
              size="md"
              className="w-full mt-2 font-medium"
              isLoading={isLoading}
              rightIcon={<ArrowRight className="w-3.5 h-3.5" />}
            >
              Create Account
            </Button>
          </form>

          <div className="mt-5 text-center border-t border-zinc-100 pt-3.5">
            <p className="text-xs text-zinc-500">
              Already have an account?{' '}
              <Link
                to="/login"
                className="font-medium text-zinc-900 hover:underline transition-colors"
              >
                Sign in
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};
