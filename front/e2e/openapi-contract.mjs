import Ajv2020 from 'ajv/dist/2020.js';
import addFormats from 'ajv-formats';
import { readFileSync } from 'node:fs';
import { load } from 'js-yaml';
import { expect } from '@playwright/test';

const contract = load(readFileSync(new URL('../../docs/05-ux-api/openapi.yaml', import.meta.url), 'utf8'));
const validator = new Ajv2020({ strict: false, allErrors: true });
addFormats(validator);

export async function expectContractResponse(response, operation, method, status) {
  expect(response.status()).toBe(status);
  expect(response.headers()['content-type']).toContain('application/json');
  const schema = contract.paths[operation]?.[method]?.responses[status]?.content?.['application/json']?.schema;
  expect(schema, `OpenAPI schema for ${method.toUpperCase()} ${operation} (${status})`).toBeDefined();

  const check = validator.compile({ ...schema, components: contract.components });
  const body = await response.json();
  expect(check(body), validator.errorsText(check.errors)).toBe(true);
  return body;
}
