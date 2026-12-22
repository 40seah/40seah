import assert from "node:assert/strict";

// Synthetic: 43 base64url characters, as a box's name is.
export const NAME = "-_aZ09".padEnd(43, "x");
export const PAIRING = `/h/${NAME}`;
export const CALENDAR = `/m/${NAME}`;

export const request = (method: string, path: string, init: RequestInit = {}) =>
    new Request(`https://relay.test${path}`, { ...init, method });

export function assertMarked(response: Response) {
    assert.equal(response.headers.get("Sync-Relay"), "1", `${response.status}`);
    assert.equal(response.headers.get("Cache-Control"), "no-store", `${response.status}`);
}

const fail = () => Promise.reject(new Error(`cannot reach ${NAME}`));

/** A store, and a bucket, on which every call fails. */
export const broken = { get: fail, put: fail, delete: fail };
