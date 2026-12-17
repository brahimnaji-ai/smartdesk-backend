import test from 'node:test';
import assert from 'node:assert/strict';
import { ticketActions } from '../src/ticket-actions.ts';

const ticket = { ownerUserId: 1, assignedTechnicianUserId: 2, status: 'RESOLVED' };
const employee = { userId: 1, role: 'EMPLOYEE' };
const technician = { userId: 2, role: 'TECHNICIAN' };
const admin = { userId: 3, role: 'ADMIN' };

test('only the owner sees resolution review', () => {
  assert.equal(ticketActions(ticket, employee).review, true);
  assert.equal(ticketActions(ticket, { ...employee, userId: 4 }).review, false);
  assert.equal(ticketActions(ticket, technician).review, false);
});

test('work actions follow assignment and status', () => {
  const assigned = { ...ticket, status: 'ASSIGNED' };
  assert.equal(ticketActions(assigned, technician).start, true);
  assert.equal(ticketActions(assigned, { ...technician, userId: 4 }).start, false);
  assert.equal(ticketActions({ ...ticket, status: 'IN_PROGRESS' }, technician).resolve, true);
  assert.equal(ticketActions({ ...ticket, status: 'CLOSED' }, employee).comment, false);
});

test('administrator controls follow the current status', () => {
  assert.equal(ticketActions({ ...ticket, status: 'OPEN' }, admin).classify, true);
  assert.equal(ticketActions({ ...ticket, status: 'ASSIGNED' }, admin).reassign, true);
  assert.equal(ticketActions(ticket, admin).reassign, false);
  assert.equal(ticketActions({ ...ticket, status: 'OPEN' }, employee).assign, false);
});
