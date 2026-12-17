import axios from 'axios'
import type { ApiResponse } from '../types/market'

export const client = axios.create({
  baseURL: '/',
  timeout: 15000,

  headers: {
    'Content-Type': 'application/json',
    Accept: 'application/json',
  },
})

export async function getData<T>(
  path: string,
  params?: Record<string, unknown>,
): Promise<T> {
  const response = await client.get<ApiResponse<T>>(
    path,
    { params },
  )

  if (!response.data.success) {
    throw new Error('API request unsuccessful')
  }

  return response.data.data
}

export async function postData<T, B>(
  path: string,
  body: B,
): Promise<T> {
  const response = await client.post<ApiResponse<T>>(
    path,
    body,
    {
      timeout: 120000,
    },
  )

  if (!response.data.success) {
    throw new Error('API request unsuccessful')
  }

  return response.data.data
}