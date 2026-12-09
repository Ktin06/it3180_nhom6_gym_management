import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { ConfigProvider } from 'antd'
import { AxiosError } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Role } from '../../../auth/roles'
import { useAuth } from '../../../auth/useAuth'
import { BranchProvider } from '../../../layouts/BranchProvider'
import { BranchSwitcher } from '../../../layouts/BranchSwitcher'
import { http } from '../../../services/http'
import type { PageQuery } from '../../../services/list-types'
import type { MaintenanceLog } from '../types/equipment'
import { EquipmentPage } from './EquipmentPage'

vi.mock('../../../auth/useAuth')

const machine = {
  id: 11,
  branchId: 1,
  code: 'TB-001',
  name: 'Máy chạy bộ T1',
  type: 'Cardio',
  roomId: 2,
  roomName: 'Khu Gym',
  purchasedAt: '2025-06-01',
  status: 'GOOD',
  openLog: null,
}

const log: MaintenanceLog = {
  id: 40,
  equipmentId: 11,
  equipmentName: machine.name,
  equipmentCode: machine.code,
  equipmentStatus: 'BROKEN',
  roomName: 'Khu Gym',
  issue: 'Băng chạy bị trượt',
  status: 'REPORTED',
  reportedBy: 7,
  reportedByName: 'Nguyễn Văn A',
  reportedDate: '2026-12-01',
  scheduledDate: null,
  completedDate: null,
  cost: null,
  createdAt: '2026-12-01T02:00:00Z',
}

function page<T>(...content: T[]) {
  return { content, page: 0, size: 20, totalPages: 1, totalElements: content.length }
}

function renderPage(role: Role = 'BRANCH_MANAGER') {
  vi.mocked(useAuth).mockReturnValue({ user: { role, email: 'staff@example.test' } } as ReturnType<
    typeof useAuth
  >)
  render(
    <ConfigProvider theme={{ token: { motion: false } }}>
      {role === 'SUPER_ADMIN' ? (
        <BranchProvider>
          <BranchSwitcher />
          <EquipmentPage />
        </BranchProvider>
      ) : (
        <EquipmentPage />
      )}
    </ConfigProvider>,
  )
}

function mockGet() {
  return vi.spyOn(http, 'get').mockImplementation(async (path) => {
    if (path === '/rooms')
      return { data: [{ id: 2, branchId: 1, name: 'Khu Gym', status: 'ACTIVE' }] }
    if (path === '/branches')
      return {
        data: [
          { id: 1, code: 'CN01', name: 'Cầu Giấy', status: 'ACTIVE' },
          { id: 2, code: 'CN02', name: 'Đống Đa', status: 'ACTIVE' },
        ],
      }
    if (path === '/equipment') return { data: page(machine) }
    if (path === '/maintenance-logs') return { data: page(log) }
    if (path === '/equipment/11/maintenance-logs') return { data: page(log) }
    throw new Error(`Unexpected path ${path}`)
  })
}

it('TC-F18.4.1-01c: M-11 nạp danh sách theo chi nhánh trên thanh chung', async () => {
  mockGet()
  renderPage('SUPER_ADMIN')
  await screen.findByRole('option', { name: 'Đống Đa (CN02)' })
  fireEvent.change(screen.getByRole('combobox', { name: 'Chi nhánh đang xem' }), {
    target: { value: '2' },
  })
  await waitFor(() =>
    expect(http.get).toHaveBeenCalledWith('/equipment', {
      params: { branchId: 2, page: 0, size: 20 },
    }),
  )
})

function mockPagedList<T>(path: string, rows: T[]) {
  const get = vi.mocked(http.get)
  const defaultGet = get.getMockImplementation()!
  get.mockImplementation(async (url, config) => {
    if (url !== path) return defaultGet(url, config)
    const { page = 0, size = 20 } = (config?.params as Partial<PageQuery> | undefined) ?? {}
    return {
      data: {
        content: rows.slice(page * size, (page + 1) * size),
        page,
        size,
        totalPages: Math.ceil(rows.length / size),
        totalElements: rows.length,
      },
    }
  })
}

beforeEach(() => {
  vi.useFakeTimers({ toFake: ['Date'] })
  vi.setSystemTime(new Date('2026-12-03T17:30:00Z'))
  mockGet()
})

afterEach(() => {
  vi.useRealTimers()
  vi.restoreAllMocks()
})

describe('M-11 Thiết bị và bảo trì', () => {
  it('TC-F11.1.1-01b: gửi bộ lọc trạng thái mặc định rỗng và hiển thị thiết bị', async () => {
    renderPage()
    expect(await screen.findByText(machine.name)).toBeVisible()
    expect(screen.getByText('TB-001')).toBeVisible()
    expect(http.get).toHaveBeenCalledWith('/equipment', { params: { page: 0, size: 20 } })
  })

  it('TC-F11.1.1-02b: tìm theo từ khóa, phòng, trạng thái và đưa kết quả về trang đầu', async () => {
    renderPage()
    await screen.findByText(machine.name)
    await screen.findByRole('option', { name: 'Khu Gym' })
    fireEvent.change(screen.getByLabelText('Tìm thiết bị'), { target: { value: ' TB-001 ' } })
    fireEvent.change(screen.getByLabelText('Phòng'), { target: { value: '2' } })
    fireEvent.change(screen.getByLabelText('Trạng thái thiết bị'), { target: { value: 'RETIRED' } })
    fireEvent.click(screen.getByRole('button', { name: 'Lọc thiết bị' }))
    await waitFor(() =>
      expect(http.get).toHaveBeenCalledWith('/equipment', {
        params: { page: 0, size: 20, roomId: 2, q: 'TB-001', status: 'RETIRED' },
      }),
    )
  })

  it.each([21, 41])(
    'TC-F11.1.1-02c: giữ bộ lọc và về trang còn dữ liệu sau khi thanh lý thiết bị cuối trang (%i thiết bị)',
    async (count) => {
      const rows = Array.from({ length: count }, (_, index) => ({
        ...machine,
        id: index + 1,
        name: `Máy tập ${index + 1}`,
      }))
      const lastPage = Math.floor((count - 1) / 20)
      mockPagedList('/equipment', rows)
      const post = vi.spyOn(http, 'post').mockImplementation(async () => ({
        data: { ...rows.pop(), status: 'RETIRED' },
      }))
      renderPage()
      await screen.findByRole('option', { name: 'Khu Gym' })
      fireEvent.change(screen.getByLabelText('Tìm thiết bị'), { target: { value: 'Máy tập' } })
      fireEvent.change(screen.getByLabelText('Phòng'), { target: { value: '2' } })
      fireEvent.click(screen.getByRole('button', { name: 'Lọc thiết bị' }))
      fireEvent.click(await screen.findByTitle(String(lastPage + 1)))
      const last = await screen.findByRole('row', { name: new RegExp(`Máy tập ${count}`) })
      fireEvent.click(within(last).getByRole('button', { name: 'Thanh lý' }))
      const dialog = within(await screen.findByRole('dialog'))
      fireEvent.click(dialog.getByRole('button', { name: 'Xác nhận thanh lý' }))

      expect(await screen.findByText(`Máy tập ${lastPage * 20}`)).toBeVisible()
      expect(post).toHaveBeenCalledOnce()
      expect(post).toHaveBeenCalledWith(`/equipment/${count}/retire`)
      expect(http.get).toHaveBeenLastCalledWith('/equipment', {
        params: { page: lastPage - 1, size: 20, q: 'Máy tập', roomId: 2 },
      })
      expect(screen.queryByText('Không có thiết bị phù hợp.')).not.toBeInTheDocument()
    },
  )

  it('TC-F11.3.1-02b: lễ tân báo hỏng và thấy nguyên thông báo 409, không có nút quản lý', async () => {
    const conflict = new AxiosError('Conflict')
    Object.assign(conflict, {
      response: { status: 409, data: { detail: 'Thiết bị đã được báo hỏng.' } },
    })
    const post = vi.spyOn(http, 'post').mockRejectedValueOnce(conflict)
    renderPage('RECEPTIONIST')
    expect(await screen.findByText(machine.name)).toBeVisible()
    expect(screen.queryByRole('button', { name: 'Thêm thiết bị' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Thanh lý' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: 'Báo hỏng' }))
    const dialog = await screen.findByRole('dialog')
    fireEvent.change(within(dialog).getByLabelText('Mô tả lỗi'), {
      target: { value: 'Băng chạy bị trượt' },
    })
    fireEvent.click(within(dialog).getByRole('button', { name: 'Gửi báo hỏng' }))
    await waitFor(() =>
      expect(within(dialog).getByText('Thiết bị đã được báo hỏng.')).toBeVisible(),
    )
    expect(post).toHaveBeenCalledWith('/equipment/11/breakdowns', { issue: 'Băng chạy bị trượt' })
  })

  it('TC-F11.2.1-01b: quản lý thêm thiết bị bằng đúng dữ liệu API', async () => {
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: machine })
    renderPage()
    fireEvent.click(screen.getByRole('button', { name: 'Thêm thiết bị' }))
    const dialog = within(await screen.findByRole('dialog'))
    fireEvent.change(dialog.getByLabelText('Tên thiết bị'), { target: { value: 'Máy mới' } })
    fireEvent.click(dialog.getByRole('button', { name: 'Lưu thiết bị' }))
    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/equipment', {
        name: 'Máy mới',
        code: null,
        type: null,
        purchasedAt: null,
        roomId: null,
      }),
    )
    expect(await screen.findByText('Đã thêm thiết bị.')).toBeVisible()
  })

  it('TC-F11.4.1-05b: quản lý hoàn tất phiếu với ngày và chi phí nguyên VND', async () => {
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: { ...log, status: 'DONE' } })
    renderPage()
    fireEvent.click(screen.getByRole('tab', { name: 'Lịch bảo trì' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Hoàn tất' }))
    const dialog = within(await screen.findByRole('dialog'))
    fireEvent.change(dialog.getByLabelText('Chi phí (đ)'), { target: { value: '350000' } })
    fireEvent.click(dialog.getByRole('button', { name: 'Hoàn tất' }))
    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/maintenance-logs/40/complete', {
        completedDate: '2026-12-04',
        cost: 350000,
      }),
    )
  })

  it('TC-F11.4.1-11d: quản lý hoàn tất phiếu báo nhầm với chi phí 0 và xem lại trong lịch sử', async () => {
    const historyRows = [log]
    mockPagedList('/equipment/11/maintenance-logs', historyRows)
    const post = vi.spyOn(http, 'post').mockImplementation(async () => {
      const completedLog: MaintenanceLog = {
        ...log,
        status: 'DONE',
        equipmentStatus: 'GOOD',
        completedDate: '2026-12-04',
        cost: 0,
        issue: `Báo nhầm: ${log.issue}`,
      }
      historyRows[0] = completedLog
      return { data: completedLog }
    })

    renderPage()
    fireEvent.click(screen.getByRole('tab', { name: 'Lịch bảo trì' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Hoàn tất' }))
    const dialog = within(await screen.findByRole('dialog'))
    const cost = dialog.getByRole('spinbutton', { name: 'Chi phí (đ)' })
    const falseAlarm = dialog.getByRole('checkbox', { name: 'Báo nhầm' })
    fireEvent.change(cost, { target: { value: '350000' } })
    fireEvent.click(falseAlarm)
    expect(cost).toBeDisabled()
    expect(cost).toHaveValue(0)
    fireEvent.click(falseAlarm)
    expect(cost).toBeEnabled()
    expect(cost).toHaveValue(350000)
    fireEvent.click(falseAlarm)
    fireEvent.click(dialog.getByRole('button', { name: 'Hoàn tất' }))

    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/maintenance-logs/40/complete', {
        completedDate: '2026-12-04',
        cost: 0,
        falseAlarm: true,
      }),
    )
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    fireEvent.click(screen.getByRole('tab', { name: 'Thiết bị' }))
    fireEvent.click(await screen.findByRole('button', { name: 'Lịch sử bảo trì' }))
    const history = within(await screen.findByRole('dialog'))
    expect(await history.findByText(`Báo nhầm: ${log.issue}`)).toBeVisible()
  })

  it('TC-F11.5.1-01b: lịch bảo trì giữ bộ lọc khi hoàn tất phiếu cuối trang', async () => {
    const rows = Array.from({ length: 21 }, (_, index) => ({
      ...log,
      id: index + 1,
      equipmentName: `Máy tập ${index + 1}`,
      status: 'SCHEDULED',
      scheduledDate: '2026-12-05',
    }))
    mockPagedList('/maintenance-logs', rows)
    const post = vi.spyOn(http, 'post').mockImplementation(async () => ({
      data: { ...rows.pop(), status: 'DONE' },
    }))
    renderPage()
    fireEvent.click(screen.getByRole('tab', { name: 'Lịch bảo trì' }))
    fireEvent.change(screen.getByLabelText('Ngày hẹn từ'), { target: { value: '2026-12-04' } })
    fireEvent.click(screen.getByRole('button', { name: 'Lọc lịch bảo trì' }))
    fireEvent.click(await screen.findByTitle('2'))
    const last = await screen.findByRole('row', { name: /Máy tập 21/ })
    fireEvent.click(within(last).getByRole('button', { name: 'Hoàn tất' }))
    const dialog = within(await screen.findByRole('dialog'))
    fireEvent.click(dialog.getByRole('button', { name: 'Hoàn tất' }))

    expect(await screen.findByText('Máy tập 20')).toBeVisible()
    expect(post).toHaveBeenCalledOnce()
    expect(post).toHaveBeenCalledWith('/maintenance-logs/21/complete', {
      completedDate: '2026-12-04',
      cost: null,
    })
    expect(http.get).toHaveBeenLastCalledWith('/maintenance-logs', {
      params: { page: 0, size: 20, from: '2026-12-04' },
    })
    expect(screen.queryByText('Không có phiếu bảo trì phù hợp.')).not.toBeInTheDocument()
  })

  it('TC-F11.2.1-10b: chủ chuỗi chọn chi nhánh trước khi tạo và tải phòng cùng chi nhánh', async () => {
    const post = vi.spyOn(http, 'post').mockResolvedValue({ data: machine })
    renderPage('SUPER_ADMIN')
    await screen.findByRole('option', { name: 'Cầu Giấy (CN01)' })
    fireEvent.click(screen.getByRole('button', { name: 'Thêm thiết bị' }))
    const dialog = within(await screen.findByRole('dialog'))
    fireEvent.change(dialog.getByLabelText('Tên thiết bị'), { target: { value: 'Máy mới' } })
    fireEvent.click(dialog.getByRole('button', { name: 'Lưu thiết bị' }))
    expect(post).not.toHaveBeenCalled()
    fireEvent.change(dialog.getByLabelText('Chi nhánh'), { target: { value: '1' } })
    await dialog.findByRole('option', { name: 'Khu Gym' })
    fireEvent.change(dialog.getByLabelText('Phòng'), { target: { value: '2' } })
    fireEvent.click(dialog.getByRole('button', { name: 'Lưu thiết bị' }))
    await waitFor(() =>
      expect(post).toHaveBeenCalledWith('/equipment', {
        name: 'Máy mới',
        code: null,
        type: null,
        roomId: 2,
        purchasedAt: null,
        branchId: 1,
      }),
    )
    expect(http.get).toHaveBeenCalledWith('/rooms', { params: { branchId: 1 } })
  })

  it('TC-F11.5.1-04b: lịch sử của huấn luyện viên ẩn chi phí', async () => {
    renderPage('TRAINER')
    fireEvent.click(await screen.findByRole('button', { name: 'Lịch sử bảo trì' }))
    const dialog = within(await screen.findByRole('dialog'))
    expect(await dialog.findByText(log.issue)).toBeVisible()
    expect(dialog.queryByText('Chi phí')).not.toBeInTheDocument()
  })
})
