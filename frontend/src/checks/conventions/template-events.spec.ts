import { readdirSync, readFileSync } from 'node:fs';
import { join, relative } from 'node:path';

// ADR-008 (review of 2026-12-17): an event of a template only calls one method of its component,
// such as (click)="save()" or (valueChange)="changeEmail($event)". The logic, even
// $event.preventDefault() or emitting an output, lives in the .ts, where a unit test reaches it.

const appRoot = join(__dirname, '..', '..', 'app');
const EVENT_BINDING = /\(([\w.-]+)\)="([^"]*)"/g;
const SINGLE_CALL = /^[a-z][A-Za-z0-9]*\((\$event|[a-z][A-Za-z0-9]*(\.[A-Za-z0-9]+)*)?\)$/;

function eventProblems(html: string): string[] {
  return [...html.matchAll(EVENT_BINDING)]
    .filter(([, , handler]) => !SINGLE_CALL.test(handler.trim()))
    .map(([binding]) => binding);
}

function templates(folder: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return templates(path);
    }
    return entry.name.endsWith('.html') ? [path] : [];
  });
}

describe('ADR-008 templates only call a method of their component on an event', () => {
  it.each([
    '<button (click)="save()">',
    '<input (input)="changeEmail($event)" />',
    '<app-row (selected)="open(sale)" />',
    '<app-row (selected)="open(sale.id)" />',
    '<form (submit)="submitForm($event)">',
  ])('ADR-008 accepts %s', (html) => {
    expect(eventProblems(html)).toEqual([]);
  });

  it.each([
    '<form (submit)="$event.preventDefault(); send.emit()">',
    '<button (click)="visible.set(!visible())">',
    '<input (valueChange)="valueChange.emit($event)" />',
    '<button (click)="count = count + 1">',
    '<button (click)="save(); close()">',
    '<button (click)="saving() ? null : save()">',
  ])('ADR-008 rejects %s', (html) => {
    expect(eventProblems(html)).toEqual([html.match(EVENT_BINDING)?.[0]]);
  });

  it('ADR-008 every template of the application follows the rule', () => {
    const problems = templates(appRoot).flatMap((path) =>
      eventProblems(readFileSync(path, 'utf8')).map(
        (binding) => `${relative(appRoot, path)}: ${binding}`,
      ),
    );

    expect(problems).toEqual([]);
  });
});
