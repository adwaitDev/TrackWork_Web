
import axios from 'axios';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL;

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach the current token to every outgoing request
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('jwt');
    // Only attach the Authorization header when a valid token actually exists in localStorage
    if (token && token !== 'null' && token !== 'undefined'){
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  }, 
  (error) => {
    console.error("Request setup failed:", error);
    return Promise.reject(error); // Still pass the error along!
  });

export default api;