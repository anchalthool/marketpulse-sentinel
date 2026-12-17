import {
  describe,
  it,
  expect,
  vi,
} from 'vitest'

import {
  client,
  getData,
  postData,
} from '../client'

describe('API Client', () => {

  it('unwraps successful GET responses', async () => {

    vi.spyOn(client, 'get').mockResolvedValue({
      data: {
        success: true,
        timestamp: '2026-12-16T15:30:00Z',
        data: [{ symbol: 'AAPL' }],
      },
    })

    const result = await getData('/api/v1/symbols')

    expect(result).toEqual([
      { symbol: 'AAPL' },
    ])
  })

  it('passes query parameters correctly', async () => {

    const mock = vi
      .spyOn(client, 'get')
      .mockResolvedValue({
        data: {
          success: true,
          data: [],
        },
      })

    await getData(
      '/api/v1/trades/AAPL',
      { limit: 100 },
    )

    expect(mock).toHaveBeenCalledWith(
      '/api/v1/trades/AAPL',
      {
        params: { limit: 100 },
      },
    )
  })

  it('rejects unsuccessful GET responses', async () => {

    vi.spyOn(client, 'get').mockResolvedValue({
      data: {
        success: false,
      },
    })

    await expect(
      getData('/api/v1/metrics')
    ).rejects.toThrow('API request unsuccessful')
  })

  it('propagates network errors', async () => {

    vi.spyOn(client, 'get').mockRejectedValue(
      new Error('Network Error')
    )

    await expect(
      getData('/api/v1/metrics')
    ).rejects.toThrow('Network Error')
  })

  it('unwraps successful POST responses', async () => {

    vi.spyOn(client, 'post').mockResolvedValue({
      data: {
        success: true,
        data: {
          replayId: 'replay-1',
        },
      },
    })

    const result = await postData(
      '/api/v1/incidents/1/replay',
      {
        mode: 'INSTANT',
        speedMultiplier: 1,
      },
    )

    expect(result).toEqual({
      replayId: 'replay-1',
    })
  })

  it('uses an extended timeout for replay requests', async () => {

    const mock = vi
      .spyOn(client, 'post')
      .mockResolvedValue({
        data: {
          success: true,
          data: {},
        },
      })

    const body = {
      mode: 'ACCELERATED',
      speedMultiplier: 10,
    }

    await postData(
      '/api/v1/incidents/1/replay',
      body,
    )

    expect(mock).toHaveBeenCalledWith(
      '/api/v1/incidents/1/replay',
      body,
      {
        timeout: 120000,
      },
    )
  })

  it('rejects unsuccessful POST responses', async () => {

    vi.spyOn(client, 'post').mockResolvedValue({
      data: {
        success: false,
      },
    })

    await expect(
      postData('/api/v1/incidents/1/replay', {})
    ).rejects.toThrow('API request unsuccessful')
  })

  it('propagates replay timeout errors', async () => {

    vi.spyOn(client, 'post').mockRejectedValue(
      new Error('timeout exceeded')
    )

    await expect(
      postData('/api/v1/incidents/1/replay', {})
    ).rejects.toThrow('timeout exceeded')
  })
})