import client from './client'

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
  const { data } = await client.post<AuthResponse>('/auth/login', {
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
  const { data } = await client.post<AuthResponse>('/auth/signup', {
    name,
    email,
    password,
  })

  return data
}

export const logoutUser = async (): Promise<void> => {
  await client.post('/auth/logout')
}
