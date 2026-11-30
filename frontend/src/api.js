const API_BASE = "http://localhost:8080/api";

export async function api(path, { method = "GET", body, token, formData } = {}) {
  const headers = {};
  if (token) headers["Authorization"] = `Bearer ${token}`;
  let payload;
  if (formData) {
    payload = formData; // browser sets multipart content-type
  } else if (body !== undefined) {
    headers["Content-Type"] = "application/json";
    payload = JSON.stringify(body);
  }
  const res = await fetch(API_BASE + path, { method, headers, body: payload });
  const text = await res.text();
  let data = {};
  try {
    data = text ? JSON.parse(text) : {};
  } catch {
    data = { message: text };
  }
  if (!res.ok) {
    throw new Error(data.message || `Request failed (HTTP ${res.status})`);
  }
  return data;
}

export const API_BASE_URL = API_BASE;
