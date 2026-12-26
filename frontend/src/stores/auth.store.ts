import { create } from 'zustand'
import { persist } from 'zustand/middleware'

export type User = {
	name: string
	email: string
}

type AuthState = {
	user: User | null
	token: string | null
	isAuthenticated: boolean

	setAuth: (token: string, user: User) => void
	logout: () => void
}

export const useAuthStore = create<AuthState>()(
	persist(
		(set) => ({
			user: null,
			token: null,
			isAuthenticated: false,

			setAuth: (token, user) =>
			set({
				token,
				user,
				isAuthenticated: true,
			}),

			logout: () =>
			set({
				user: null,
				token: null,
				isAuthenticated: false,
			}),
		}),
		{
			name: 'krikbuzz-auth',
			partialize: (state) => ({
				user: state.user,
				token: state.token,
				isAuthenticated: state.isAuthenticated,
			}),
		}
	)
)

