import axios from 'axios'

const API_URL = 'http://localhost:8080/api/auth'

export type AuthUser = {
	name: string
	email: string
}

export type AuthResponse = {
	token: string
	user: AuthUser
}

export const loginUser = async (
	email: string,
	password: string
): Promise<AuthResponse> => {
	const { data } = await axios.post<AuthResponse>(`${API_URL}/login`, {
		email,
		password,
	})

	return data
}

export const signupUser = async (
	name: string,
	email: string,
	password: string
): Promise<AuthResponse> => {
	const { data } = await axios.post<AuthResponse>(`${API_URL}/signup`, {
		name,
		email,
		password,
	})

	return data
}
