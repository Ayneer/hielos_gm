import { TestBed } from '@angular/core/testing';
import { API_BASE_URL } from './api-base-url';

describe('FR-ACC-002 API_BASE_URL', () => {
  it('FR-ACC-002 points to the prefix of the API in the same origin by default (ADR-001, section 3)', () => {
    expect(TestBed.inject(API_BASE_URL)).toBe('/api/v1');
  });
});
