import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { ConfigProvider } from 'antd'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useAuth } from '../../../auth/useAuth'
import { BranchContext } from '../../../hooks/useSelectedBranch'
import { http } from '../../../services/http'
import { AuditLogPage } from '../pages/AuditLogPage'
import type { AuditActor, AuditLogDates, AuditLogQuery } from '../types/audit-logs'

vi.mock('../../../auth/useAuth')

const refund = {
  id: 1042,
  createdAt: '2026-12-02T17:30:09Z',
  userId: 7,
  actorName: 'Nguyễn Văn A',
  actorRole: 'BRANCH_MANAGER',
  branchId: 1,
  branchName: 'Cầu Giấy',
  action: 'REFUND',
  entity: 'invoices',
  entityId: 12,
  changedFields: ['total'],
}

const system = {
  ...refund,
  id: 1041,
  createdAt: '2026-12-02T17:20:00Z',
  userId: null,
  actorName: null,
  actorRole: null,
  branchId: null,
  branchName: null,
  action: 'FUTURE_ACTION',
  entity: 'future_table',
}

const actor = { userId: 7, name: 'Nguyễn Văn A', role: 'BRANCH_MANAGER' }

let requests: ReturnType<typeof mockRequests>

function mockRequests(
  actorsForDates: (dates: AuditLogDates) => AuditActor[] | Promise<AuditActor[]> = () => [actor],
) {
  return vi.spyOn(http, 'get').mockImplementation(async (url, config) => {
    if (url === '/invoices/branches') return { data: [{ id: 1, name: 'Cầu Giấy' }] }
    if (url === '/audit-logs/actors') {
      return { data: await actorsForDates(config?.params as AuditLogDates) }
    }
    if (url === '/audit-logs/1042') {
      return {
        data: {
          ...refund,
          oldValue: { price: 1500000, name: '3 tháng', removed: true },
          newValue: { price: 1200000, name: '3 tháng' },
          ip: null,
        },
      }
    }
    if (url === '/audit-logs') {
      const page = (config?.params as AuditLogQuery | undefined)?.page ?? 0
      return {
        data: {
          content: page ? [system] : [refund, system],
          page,
          size: 20,
          totalPages: 2,
          totalElements: 22,
        },
      }
    }
    throw new Error(`Unexpected path: ${url}`)
  })
}

function makeBranchContext(branchId: number | null) {
  return {
    branchId,
    branches: [],
    owner: true,
    isChain: branchId === null,
    loading: false,
    needsSingleBranch: () => branchId === null,
    selectBranch: () => {},
    reload: () => {},
  }
}

function renderPage(role: 'SUPER_ADMIN' | 'BRANCH_MANAGER' = 'SUPER_ADMIN', branchId: number | null = null) {
  vi.mocked(useAuth).mockReturnValue({ user: { role, email: 'staff@example.test' } } as ReturnType<
    typeof useAuth
  >)
  return render(
    <ConfigProvider theme={{ token: { motion: false } }}>
      <BranchContext.Provider value={makeBranchContext(branchId)}>
        <AuditLogPage />
      </BranchContext.Provider>
    </ConfigProvider>,
  )
}

async function expectResolvedRange(fromDate: string, toDate: string, expected: AuditLogDates) {
  fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: fromDate } })
  fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: toDate } })
  fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))
  await waitFor(() => {
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(2)
    expect(requests).toHaveBeenCalledWith('/audit-logs', {
      params: { ...expected, page: 0, size: 20 },
    })
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs/actors').at(-1)).toEqual([
      '/audit-logs/actors',
      { params: expected },
    ])
  })
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date('2026-12-03T17:30:00Z'))
  requests = mockRequests()
})

afterEach(() => {
  vi.useRealTimers()
  vi.restoreAllMocks()
})

describe('M-17 Nhật ký hoạt động', () => {
  it('TC-F17.2.1-06b: hiển thị nhãn tiếng Việt, giờ Việt Nam, Hệ thống và mã chưa biết', async () => {
    renderPage()
    const table = within(await screen.findByRole('table', { name: 'Danh sách nhật ký' }))
    expect(table.getByText('Nguyễn Văn A – Quản lý chi nhánh')).toBeVisible()
    expect(table.getByText('Hoàn tiền')).toBeVisible()
    expect(table.getByText('Hóa đơn')).toBeVisible()
    expect(table.getByText('03/12/2026 00:30:09', { selector: 'time' })).toBeVisible()
    expect(table.getByText('Hệ thống')).toBeVisible()
    expect(table.getByText('FUTURE_ACTION')).toBeVisible()
    expect(table.getByText('future_table')).toBeVisible()
    expect(requests).toHaveBeenCalledWith('/audit-logs', {
      params: { fromDate: '2026-11-28', toDate: '2026-12-04', page: 0, size: 20 },
    })
  })

  it('TC-F17.3.1-01b: tô nổi giá đã đổi, định dạng tiền và hiện dấu gạch khi thiếu giá trị', async () => {
    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: 'Xem chi tiết nhật ký 1042' }))
    const dialog = await screen.findByRole('dialog')
    const price = await within(dialog).findByRole('row', { name: /price 1\.500\.000 1\.200\.000/ })
    expect(price).toHaveClass('audit-log-changed')
    expect(within(dialog).getByRole('row', { name: /name 3 tháng 3 tháng/ })).not.toHaveClass(
      'audit-log-changed',
    )
    await waitFor(() =>
      expect(within(dialog).getByRole('row', { name: /removed.*—/ })).toBeVisible(),
    )
    expect(requests).toHaveBeenCalledWith('/audit-logs/1042')
  })

  it('TC-F17.2.1-04b: chặn 32 ngày và cho lọc đúng 31 ngày', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-01' } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '2027-01-01' } })
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))
    expect(screen.getByText('Khoảng ngày tối đa 31 ngày.')).toBeVisible()
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(1)
    expect(
      requests.mock.calls.some(
        ([, config]) => (config?.params as AuditLogQuery | undefined)?.toDate === '2027-01-01',
      ),
    ).toBe(false)

    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '2026-12-31' } })
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { fromDate: '2026-12-01', toDate: '2026-12-31', page: 0, size: 20 },
      }),
    )
  })

  it('TC-F17.2.1-02b: phân trang, áp dụng bộ lọc về trang đầu và gửi đúng trường theo hợp đồng', async () => {
    const view = renderPage('SUPER_ADMIN', 1)
    fireEvent.click(await screen.findByTitle('2'))
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { fromDate: '2026-11-28', toDate: '2026-12-04', branchId: 1, page: 1, size: 20 },
      }),
    )
    await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
    fireEvent.change(screen.getByLabelText('Người thao tác'), { target: { value: '7' } })
    fireEvent.change(screen.getByLabelText('Bảng dữ liệu'), { target: { value: 'invoices' } })
    fireEvent.change(screen.getByLabelText('Hành động'), { target: { value: 'REFUND' } })
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: {
          fromDate: '2026-11-28',
          toDate: '2026-12-04',
          page: 0,
          size: 20,
          userId: 7,
          entity: 'invoices',
          action: 'REFUND',
          branchId: 1,
        },
      }),
    )
    // Đổi ô chọn chi nhánh trên thanh trên sang "Toàn chuỗi" (null) thì bỏ lọc branchId.
    view.rerender(
      <ConfigProvider theme={{ token: { motion: false } }}>
        <BranchContext.Provider value={makeBranchContext(null)}>
          <AuditLogPage />
        </BranchContext.Provider>
      </ConfigProvider>,
    )
    await waitFor(() =>
      expect(requests).toHaveBeenLastCalledWith('/audit-logs', {
        params: {
          fromDate: '2026-11-28',
          toDate: '2026-12-04',
          page: 0,
          size: 20,
          userId: 7,
          entity: 'invoices',
          action: 'REFUND',
        },
      }),
    )
  })

  it('TC-F17.2.1-02c: giữ người đã chọn khi khoảng mới vẫn có người đó', async () => {
    let finish = () => {}
    requests = mockRequests(({ fromDate }) =>
      fromDate === '2026-12-01'
        ? new Promise((resolve) => {
            finish = () => resolve([actor])
          })
        : [actor],
    )
    renderPage()
    await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
    const picker = screen.getByLabelText('Người thao tác')
    const apply = screen.getByRole('button', { name: 'Áp dụng bộ lọc' })
    fireEvent.change(picker, { target: { value: '7' } })
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-01' } })

    expect(picker).toHaveValue('7')
    expect(apply).toBeDisabled()
    await act(async () => finish())
    expect(picker).toHaveValue('7')
    fireEvent.click(apply)
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { fromDate: '2026-12-01', toDate: '2026-12-04', page: 0, size: 20, userId: 7 },
      }),
    )
  })

  it('TC-F17.2.1-02d: chỉ bỏ người đã chọn khi danh sách khoảng mới xác nhận không còn người đó', async () => {
    let finish = () => {}
    requests = mockRequests(({ fromDate }) =>
      fromDate === '2026-12-01'
        ? new Promise((resolve) => {
            finish = () => resolve([])
          })
        : [actor],
    )
    renderPage()
    await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
    const picker = screen.getByLabelText('Người thao tác')
    fireEvent.change(picker, { target: { value: '7' } })
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-01' } })
    expect(picker).toHaveValue('7')

    await act(async () => finish())
    expect(picker).toHaveValue('')
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { fromDate: '2026-12-01', toDate: '2026-12-04', page: 0, size: 20 },
      }),
    )
  })

  it('TC-F17.2.1-02e: giữ người đã chọn khi tải danh sách khoảng mới thất bại', async () => {
    requests = mockRequests(({ fromDate }) => {
      if (fromDate === '2026-12-01') throw new Error('Mất kết nối')
      return [actor]
    })
    renderPage()
    await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
    const picker = screen.getByLabelText('Người thao tác')
    fireEvent.change(picker, { target: { value: '7' } })
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-12-01' } })
    await screen.findByText(/Không tải được người thao tác/)
    expect(picker).toHaveValue('7')
  })

  it('TC-F17.2.1-04c: bỏ cả hai ngày dùng 7 ngày gần nhất theo giờ Việt Nam cho cả hai API', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    await expectResolvedRange('', '', { fromDate: '2026-11-28', toDate: '2026-12-04' })
  })

  it('TC-F17.2.1-04d: chỉ nhập đến ngày thì hai API lấy từ ngày đó trừ 6 ngày', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    await expectResolvedRange('', '2026-12-01', { fromDate: '2026-11-25', toDate: '2026-12-01' })
  })

  it('TC-F17.2.1-04e: chỉ nhập từ ngày thì hai API lấy đến hôm nay theo giờ Việt Nam', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    await expectResolvedRange('2026-11-30', '', { fromDate: '2026-11-30', toDate: '2026-12-04' })
  })

  it('TC-F17.2.1-04f: kiểm tra giới hạn 31 ngày cả khi suy ra ngày kết thúc', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-11-03' } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))

    expect(screen.getByText('Khoảng ngày tối đa 31 ngày.')).toBeVisible()
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(1)
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs/actors')).toHaveLength(1)
  })

  it('TC-F17.2.1-04g: hai đầu để trống dùng khoảng 7 ngày tại lúc áp dụng qua nửa đêm', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '' } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '' } })
    vi.setSystemTime(new Date('2026-12-04T17:00:01Z'))
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))

    const dates = { fromDate: '2026-11-29', toDate: '2026-12-05' }
    await waitFor(() => {
      expect(requests).toHaveBeenCalledWith('/audit-logs/actors', { params: dates })
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { ...dates, page: 0, size: 20 },
      })
    })
  })

  it('TC-F17.2.1-04h: kiểm tra lại giới hạn 31 ngày khi qua nửa đêm', async () => {
    renderPage()
    await screen.findByText('Hệ thống')
    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: '2026-11-04' } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '' } })
    vi.setSystemTime(new Date('2026-12-04T17:00:01Z'))
    fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))

    expect(screen.getByText('Khoảng ngày tối đa 31 ngày.')).toBeVisible()
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(1)
    expect(
      requests.mock.calls.some(
        ([, config]) => (config?.params as AuditLogDates | undefined)?.toDate === '2026-12-05',
      ),
    ).toBe(false)
  })

  it.each([true, false])(
    'TC-F17.2.1-02f: áp dụng qua nửa đêm chỉ giữ người còn trong khoảng mới (%s)',
    async (stillPresent) => {
      let finish = () => {}
      const dates = { fromDate: '2026-11-28', toDate: '2026-12-05' }
      requests = mockRequests(({ toDate }) =>
        toDate === dates.toDate
          ? new Promise<AuditActor[]>((resolve) => {
              finish = () => resolve(stillPresent ? [actor] : [])
            })
          : [actor],
      )
      renderPage()
      await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
      const picker = screen.getByLabelText('Người thao tác')
      fireEvent.change(picker, { target: { value: '7' } })
      fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '' } })
      vi.setSystemTime(new Date('2026-12-04T17:00:01Z'))
      fireEvent.click(screen.getByRole('button', { name: 'Áp dụng bộ lọc' }))

      await waitFor(() =>
        expect(requests).toHaveBeenCalledWith('/audit-logs/actors', { params: dates }),
      )
      expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(1)
      expect(picker).toHaveValue('7')
      await act(async () => finish())

      expect(picker).toHaveValue(stillPresent ? '7' : '')
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { ...dates, page: 0, size: 20, userId: stillPresent ? 7 : undefined },
      })
    },
  )

  it('TC-F17.2.1-02g: đổi ngày khi đang chờ người thao tác thì bỏ lần áp dụng cũ', async () => {
    let finish = () => {}
    const firstDates = { fromDate: '2026-11-28', toDate: '2026-12-05' }
    const latestDates = { fromDate: '2026-12-01', toDate: '2026-12-05' }
    requests = mockRequests(({ fromDate, toDate }) =>
      fromDate === firstDates.fromDate && toDate === firstDates.toDate
        ? new Promise<AuditActor[]>((resolve) => {
            finish = () => resolve([])
          })
        : [actor],
    )
    renderPage()
    await screen.findByRole('option', { name: 'Nguyễn Văn A – Quản lý chi nhánh' })
    const picker = screen.getByLabelText('Người thao tác')
    const apply = screen.getByRole('button', { name: 'Áp dụng bộ lọc' })
    fireEvent.change(picker, { target: { value: '7' } })
    fireEvent.change(screen.getByLabelText('Đến ngày'), { target: { value: '' } })
    vi.setSystemTime(new Date('2026-12-04T17:00:01Z'))
    fireEvent.click(apply)
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs/actors', { params: firstDates }),
    )

    fireEvent.change(screen.getByLabelText('Từ ngày'), { target: { value: latestDates.fromDate } })
    await waitFor(() => expect(picker).toBeEnabled())
    await act(async () => finish())
    expect(picker).toHaveValue('7')
    expect(requests.mock.calls.filter(([url]) => url === '/audit-logs')).toHaveLength(1)

    fireEvent.click(apply)
    await waitFor(() =>
      expect(requests).toHaveBeenCalledWith('/audit-logs', {
        params: { ...latestDates, page: 0, size: 20, userId: 7 },
      }),
    )
  })

  it('TC-F17.2.2-02b: quản lý chi nhánh không có ô lọc và không tải danh mục chi nhánh', async () => {
    renderPage('BRANCH_MANAGER')
    await screen.findByText('Hệ thống')
    expect(screen.queryByRole('combobox', { name: 'Chi nhánh' })).not.toBeInTheDocument()
    expect(requests.mock.calls.some(([url]) => url === '/invoices/branches')).toBe(false)
    expect(requests).toHaveBeenCalledWith('/audit-logs/actors', {
      params: { fromDate: '2026-11-28', toDate: '2026-12-04' },
    })
  })
})
