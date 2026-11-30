import { cleanup, render, screen, within } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import DataTable, { type DataColumn } from '../../components/DataTable';

const events = [{ id: 7, title: 'Org Fair', budget: 10000 }, { id: 8, title: 'Workshop', budget: 0 }];
const columns: DataColumn<(typeof events)[number]>[] = [
  { header: 'Event', render: (event) => <strong>{event.title}</strong> },
  { header: 'Budget', align: 'right', render: (event) => event.budget },
];
const props = {
  caption: 'Event budgets',
  columns,
  rowKey: (event: (typeof events)[number]) => event.id,
  emptyMessage: 'No events yet.',
};

afterEach(cleanup);

describe('DataTable', () => {
  it('FE-TBL-01 associates a caption and scoped headers with the table', () => {
    render(<DataTable {...props} rows={events} />);

    const table = screen.getByRole('table', { name: 'Event budgets' });
    expect(within(table).getByRole('columnheader', { name: 'Event' })).toHaveAttribute('scope', 'col');
    expect(within(table).getByRole('columnheader', { name: 'Budget' })).toHaveClass('text-right');
  });

  it('FE-TBL-02 renders every row and preserves a numeric zero', () => {
    render(<DataTable {...props} rows={events} />);

    const row = screen.getByRole('row', { name: /Workshop/ });
    expect(within(row).getByRole('cell', { name: '0' })).toBeVisible();
    expect(screen.getByRole('row', { name: /Org Fair 10000/ })).toBeVisible();
  });

  it('FE-TBL-03 uses the empty message when there are no loaded rows', () => {
    render(<DataTable {...props} rows={[]} />);

    expect(screen.getByText('No events yet.')).toBeVisible();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });
});
