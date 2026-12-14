import { http } from "./http";

export const listProspects = (params = {}) => http.get("/api/prospects", { params }).then((r) => r.data);
export const rankProspects = (criteria, params) => http.post("/api/prospects/target-fit", criteria, { params }).then((r) => r.data);
export const explainProspectFit = (id, criteria, language) => http.post(`/api/prospects/${id}/target-fit/explain`, criteria, { params: { language }, timeout: 125000 }).then((r) => r.data);
export const getProspectProviderStatus = () => http.get("/api/prospects/provider-status").then((r) => r.data);
// One Brave search and up to ten Apollo lookups can run in the same request.
export const discoverProspects = (payload) => http.post("/api/prospects/discover", payload, { timeout: payload.autoEnrich ? 760000 : 60000 }).then((r) => r.data);
export const enrichProspect = (id, jobTitles = []) => http.post(`/api/prospects/${id}/enrich`, { jobTitles }).then((r) => r.data);
export const setProspectStatus = (id, status) => http.patch(`/api/prospects/${id}/status`, { status }).then((r) => r.data);
export const suppressProspect = (id, reason = "Manual suppression") => http.post(`/api/prospects/${id}/suppress`, { reason }).then((r) => r.data);
export const generateProspectDraft = (id, payload) => http.post(`/api/prospects/${id}/ai-draft`, payload).then((r) => r.data);
export const createProspectEmail = (id, payload) => http.post(`/api/prospects/${id}/emails`, payload).then((r) => r.data);
export const queueProspectEmail = (id) => http.post(`/api/prospects/emails/${id}/queue`).then((r) => r.data);
export const listProspectEmails = (params = {}) => http.get("/api/prospects/emails", { params }).then((r) => r.data);
export const syncProspectInbox = () => http.post("/api/prospects/inbox/sync").then((r) => r.data);

export const importTextileDirectory = () => http.post("/api/prospects/textile-directory").then(r => r.data);
