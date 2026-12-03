import axios from 'axios';
import { ApiError } from '../types/common';

export function extractApiErrorMessage(err: unknown, fallback: string): string {
  if (axios.isAxiosError<ApiError>(err) && err.response?.data?.message) {
    return err.response.data.message;
  }
  return fallback;
}
