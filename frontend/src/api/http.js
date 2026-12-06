import axios from "axios";

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "",
  timeout: 60_000,
});

http.interceptors.response.use(
  (response) => response,
  (error) => {
    error.__friendlyMessage =
      error?.response?.data?.message ||
      error?.response?.data?.error ||
      error?.message ||
      "请求失败";
    return Promise.reject(error);
  },
);
