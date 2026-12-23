import { useState } from 'react'
import type { ChangeEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuthStore } from '../../stores/auth.store'
import { loginUser } from '../../api/auth.api'
import axios from 'axios'

const inputClass =
  'w-full p-4 text-sm bg-gray-50 border border-gray-200 rounded text-gray-600 focus:outline-none focus:ring-2 focus:ring-red-500'

const Login = () => {
  const [formData, setFormData] = useState({
    email: '',
    password: '',
    remember: false,
  })

  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const setAuth = useAuthStore(state => state.setAuth)
  const navigate = useNavigate()

  const handleSubmit = async (e: React.SubmitEvent<HTMLFormElement>) => {
    e.preventDefault()
    setError('')
    setLoading(true)

    try {
      const response = await loginUser(formData.email, formData.password)

      setAuth(response.token, response.user)
      navigate('/matches')
    } catch (err) {
      if (axios.isAxiosError(err)) {
        setError(err.response?.data?.message || 'Invalid email or password')
      } else {
        setError('Something went wrong. Please try again.')
      }
    } finally {
      setLoading(false)
    }
  }

  const handleChange = (e: ChangeEvent<HTMLInputElement>) => {
    const { name, value, type, checked } = e.target

    setFormData(prev => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }))
  }

  return (
    <section className="flex justify-center items-center min-h-dvh bg-gray-800 p-4">
      <form
        onSubmit={handleSubmit}
        className="max-w-md w-full bg-gray-900 rounded p-6 space-y-4"
      >
        <div className="mb-4">
          <p className="text-gray-400">Sign In</p>
          <h2 className="text-xl font-bold text-white">Welcome back</h2>
        </div>

        <input
          className={inputClass}
          name="email"
          type="email"
          placeholder="Email"
          value={formData.email}
          onChange={handleChange}
          required
        />

        <input
          className={inputClass}
          name="password"
          type="password"
          placeholder="Password"
          value={formData.password}
          onChange={handleChange}
          required
        />

        {error && <p className="text-sm text-red-400">{error}</p>}

        <button
          type="submit"
          disabled={loading}
          className="w-full py-4 bg-red-600 hover:bg-red-700 disabled:opacity-50 rounded text-sm font-bold text-gray-50 transition duration-200"
        >
          {loading ? 'Signing In...' : 'Sign In'}
        </button>

        <div className="flex items-center justify-between">
          <label className="flex items-center gap-2 text-sm text-gray-400">
            <input
              className="h-4 w-4 accent-red-600"
              name="remember"
              type="checkbox"
              checked={formData.remember}
              onChange={handleChange}
            />
            Remember me
          </label>

          <Link
            to="/forgot-password"
            className="text-sm text-red-500 hover:underline"
          >
            Forgot password?
          </Link>
        </div>

        <p className="text-sm text-gray-400">
          New here?{' '}
          <Link to="/signup" className="text-red-500 hover:underline">
            Sign Up
          </Link>
        </p>
      </form>
    </section>
  )
}

export default Login
