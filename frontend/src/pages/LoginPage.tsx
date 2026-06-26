import { zodResolver } from '@hookform/resolvers/zod'
import { Building2 } from 'lucide-react'
import { useForm } from 'react-hook-form'
import { useNavigate } from 'react-router-dom'
import { z } from 'zod'
import { Button, Field, Input } from '../components/ui'
import { useToast } from '../components/Toast'
import { useAuth } from '../features/auth/AuthContext'
import { getApiErrorMessage } from '../lib/api'

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1),
})

type LoginValues = z.infer<typeof loginSchema>

export function LoginPage() {
  const { loginStaff } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: 'admin@example.com',
      password: 'password123',
    },
  })

  const onSubmit = handleSubmit(async (values) => {
    try {
      const user = await loginStaff(values.email, values.password)
      showToast(`Welcome, ${user.fullName}`, 'success')
      navigate(user.role === 'ADMIN' ? '/admin/spaces' : '/admin/bookings', { replace: true })
    } catch (error) {
      showToast(getApiErrorMessage(error), 'error')
    }
  })

  return (
    <div className="grid min-h-screen place-items-center bg-[#f6f7f4] p-4">
      <form onSubmit={onSubmit} className="w-full max-w-sm rounded-lg border border-zinc-200 bg-white p-6 shadow-sm">
        <div className="mb-6 flex items-center gap-3">
          <div className="grid h-10 w-10 place-items-center rounded-md bg-emerald-800 text-white">
            <Building2 size={20} />
          </div>
          <div>
            <h1 className="text-lg font-semibold text-zinc-950">CoWorkly Operations</h1>
            <p className="text-sm text-zinc-500">Admin and staff dashboard</p>
          </div>
        </div>

        <div className="grid gap-4">
          <Field label="Email" error={errors.email?.message}>
            <Input autoComplete="email" {...register('email')} />
          </Field>
          <Field label="Password" error={errors.password?.message}>
            <Input type="password" autoComplete="current-password" {...register('password')} />
          </Field>
          <Button type="submit" disabled={isSubmitting} className="w-full">
            {isSubmitting ? 'Signing in...' : 'Sign in'}
          </Button>
        </div>
      </form>
    </div>
  )
}
