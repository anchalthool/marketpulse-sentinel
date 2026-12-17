import {
  describe,
  it,
  expect,
} from 'vitest'

import {
  render,
  screen,
} from '@testing-library/react'

import Panel from '../Panel'

describe('Panel', () => {

  it('renders the panel heading', () => {

    render(
      <Panel title="Market Analytics">
        <p>Content</p>
      </Panel>
    )

    expect(
      screen.getByRole('heading', {
        name: 'Market Analytics',
      })
    ).toBeInTheDocument()
  })

  it('renders nested content', () => {

    render(
      <Panel title="Market Analytics">
        <button>View trades</button>
      </Panel>
    )

    expect(
      screen.getByRole('button', {
        name: 'View trades',
      })
    ).toBeInTheDocument()
  })

  it('accepts custom CSS classes', () => {

    const { container } = render(
      <Panel
        title="System Metrics"
        className="custom-panel"
      >
        Content
      </Panel>
    )

    expect(
      container.querySelector('section')
    ).toHaveClass('custom-panel')
  })
})