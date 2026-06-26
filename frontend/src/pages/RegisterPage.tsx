import { zodResolver } from '@hookform/resolvers/zod'
import { ArrowLeft, Zap } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { useToast } from '../components/Toast'
import { Button, Field, Input } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'
import { getApiErrorMessage } from '../lib/api'

const registerSchema = z.object({
  fullName: z.string().min(1, 'Full name is required'),
  email: z.string().email(),
  password: z.string().min(8, 'Password must be at least 8 characters'),
})

type RegisterValues = z.infer<typeof registerSchema>

export function RegisterPage() {
  const { registerCustomer } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { fullName: '', email: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      await registerCustomer(values)
      showToast('Account created', 'success')
      navigate('/spaces', { replace: true })
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error')
    }
  })

  return (
    <div className="grid min-h-screen place-items-center bg-[#f7f8f3] p-4 text-zinc-950">
      <form onSubmit={onSubmit} className="w-full max-w-sm rounded-lg border border-zinc-200 bg-white p-6 shadow-xl">
        <Link to="/" className="mb-5 inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 hover:text-zinc-950">
          <ArrowLeft size={15} />
          Back to home
        </Link>
        <div className="mb-6 flex items-center gap-3">
          <div className="grid h-10 w-10 place-items-center rounded-md bg-zinc-950 text-lime-300">
            <Zap size={20} />
          </div>
          <div>
            <h1 className="text-lg font-black">Create Customer Account</h1>
            <p className="text-sm text-zinc-500">Start booking CoWorkly spaces</p>
          </div>
        </div>
        <div className="grid gap-4">
          <Field label="Full name" error={errors.fullName?.message}>
            <Input autoComplete="name" {...register('fullName')} />
          </Field>
          <Field label="Email" error={errors.email?.message}>
            <Input autoComplete="email" {...register('email')} />
          </Field>
          <Field label="Password" error={errors.password?.message}>
            <Input type="password" autoComplete="new-password" {...register('password')} />
          </Field>
          <Button type="submit" disabled={isSubmitting} className="w-full bg-zinc-950 hover:bg-zinc-800">
            {isSubmitting ? 'Creating...' : 'Create account'}
          </Button>
        </div>
        <p className="mt-5 text-center text-sm text-zinc-500">
          Already have an account?{' '}
          <Link to="/customer/login" className="font-semibold text-zinc-950 underline">
            Sign in
          </Link>
        </p>
      </form>
    </div>
  )
}
