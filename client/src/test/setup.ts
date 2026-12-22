import '@testing-library/jest-dom/vitest';

// Node's built-in localStorage global shadows jsdom's implementation in this environment
// (fails with "setItem is not a function"); swap in an in-memory stand-in.
class MemoryStorage implements Storage {
  private store = new Map<string, string>();
  get length() { return this.store.size; }
  clear() { this.store.clear(); }
  getItem(key: string) { return this.store.get(key) ?? null; }
  key(index: number) { return Array.from(this.store.keys())[index] ?? null; }
  removeItem(key: string) { this.store.delete(key); }
  setItem(key: string, value: string) { this.store.set(key, value); }
}
Object.defineProperty(window, 'localStorage', { value: new MemoryStorage(), configurable: true });

afterEach(() => {
  window.localStorage.clear();
});
