import { zodResolver } from '@hookform/resolvers/zod'
import { ArrowLeft, Zap } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { useToast } from '../components/Toast'
import { Button, Field, Input } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'
import { getApiErrorMessage } from '../lib/api'

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
})

type LoginValues = z.infer<typeof loginSchema>

export function CustomerLoginPage() {
  const { loginCustomer } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const from = typeof location.state?.from === 'string' ? location.state.from : '/spaces'
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      const user = await loginCustomer(values.email, values.password)
      showToast(`Welcome, ${user.fullName}`, 'success')
      navigate(from, { replace: true })
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error')
    }
  })

  return (
    <div className="grid min-h-screen place-items-center bg-[#121411] p-4 text-white">
      <form onSubmit={onSubmit} className="w-full max-w-sm rounded-lg border border-white/10 bg-white p-6 text-zinc-950 shadow-xl">
        <Link to="/" className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 hover:text-zinc-950">
          <ArrowLeft size={15} />
          Back to home
        </Link>
        <div className="mb-6 flex items-center gap-3">
          <div className="grid h-10 w-10 place-items-center rounded-md bg-zinc-950 text-lime-300">
            <Zap size={20} />
          </div>
          <div>
            <h1 className="text-lg font-black">Customer Login</h1>
            <p className="text-sm text-zinc-500">Book spaces and manage invoices</p>
          </div>
        </div>
        <div className="grid gap-4">
          <Field label="Email" error={errors.email?.message}>
            <Input autoComplete="email" {...register('email')} />
          </Field>
          <Field label="Password" error={errors.password?.message}>
            <Input type="password" autoComplete="current-password" {...register('password')} />
          </Field>
          <Button type="submit" disabled={isSubmitting} className="w-full bg-zinc-950 hover:bg-zinc-800">
            {isSubmitting ? 'Signing in...' : 'Sign in'}
          </Button>
        </div>
        <p className="mt-5 text-center text-sm text-zinc-500">
          New to CoWorkly?{' '}
          <Link to="/register" className="font-semibold text-zinc-950 underline">
            Create account
          </Link>
        </p>
      </form>
    </div>
  )
}
