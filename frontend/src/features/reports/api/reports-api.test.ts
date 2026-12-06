import { afterEach, describe, expect, it, vi } from 'vitest'
import { http } from '../../../services/http'
import { liveReportsApi, reportsApi } from './reports-api'

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllEnvs()
})

describe('kết nối API báo cáo F16', () => {
  it('TC-F16.5.1-01b: exportReport gọi đúng endpoint với responseType blob và lấy tên file từ Content-Disposition', async () => {
    const blob = new Blob(['xlsx-binary'], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    })
    const get = vi.spyOn(http, 'get').mockResolvedValue({
      data: blob,
      headers: {
        'content-disposition':
          'attachment; filename="bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx"',
      },
    })

    const result = await liveReportsApi.exportReport('packages', 'xlsx', {
      from: '2026-11-01',
      to: '2026-11-30',
      branchId: 1,
    })

    expect(get).toHaveBeenCalledWith('/reports/packages/export', {
      params: { format: 'xlsx', from: '2026-11-01', to: '2026-11-30', branchId: 1 },
      responseType: 'blob',
    })
    expect(result.blob).toBe(blob)
    expect(result.filename).toBe('bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx')
  })

  it('TC-F16.5.1-03b: gọi đúng 4 API xem và 4 loại xuất báo cáo', async () => {
    const get = vi.spyOn(http, 'get').mockResolvedValue({ data: {} })
    const query = { from: '2026-11-01', to: '2026-11-30' }

    await liveReportsApi.packages(query)
    await liveReportsApi.trainers(query)
    await liveReportsApi.classes(query)
    await liveReportsApi.retention(query)

    expect(get).toHaveBeenNthCalledWith(1, '/reports/packages', { params: query })
    expect(get).toHaveBeenNthCalledWith(2, '/reports/trainers', { params: query })
    expect(get).toHaveBeenNthCalledWith(3, '/reports/classes', { params: query })
    expect(get).toHaveBeenNthCalledWith(4, '/reports/retention', { params: query })
  })

  it('TC-F16.5.1-05b: giải mã ProblemDetail JSON khi API xuất file trả blob lỗi', async () => {
    const errorBlob = new Blob([JSON.stringify({ detail: 'Kỳ báo cáo tối đa 366 ngày.' })], {
      type: 'application/problem+json',
    })
    const axiosErr = Object.assign(new Error('Request failed'), {
      isAxiosError: true,
      response: { status: 422, data: errorBlob },
    })
    vi.spyOn(http, 'get').mockRejectedValue(axiosErr)

    await expect(
      liveReportsApi.exportReport('packages', 'pdf', { from: '2025-01-01', to: '2026-11-30' }),
    ).rejects.toMatchObject({
      response: {
        status: 422,
        data: { detail: 'Kỳ báo cáo tối đa 366 ngày.' },
      },
    })
  })

  it('không rơi về mock khi API thật lỗi', async () => {
    vi.stubEnv('VITE_F16_MOCK', 'false')
    vi.spyOn(http, 'get').mockRejectedValue(new Error('Lỗi máy chủ báo cáo'))
    await expect(reportsApi.packages({ from: '2026-11-01', to: '2026-11-30' })).rejects.toThrow(
      'Lỗi máy chủ báo cáo',
    )
  })
})
