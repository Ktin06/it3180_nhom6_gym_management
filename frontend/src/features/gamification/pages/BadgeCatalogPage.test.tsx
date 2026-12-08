import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError, AxiosHeaders } from 'axios'
import { Link, MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { beginSession } from '../../../auth/session-store'
import { gamificationApi } from '../api/gamification-api'
import type { Badge } from '../types/gamification'
import { BadgeCatalogPage } from './BadgeCatalogPage'

function badge(overrides: Partial<Badge> = {}): Badge {
  return {
    id: 5,
    code: 'BADGE_STREAK_07',
    name: 'Chuỗi 7 ngày tập',
    description: null,
    icon: 'fire',
    ruleType: 'STREAK',
    threshold: 7,
    status: 'ACTIVE',
    earnedCount: 3,
    createdAt: '2026-12-06T02:00:00Z',
    updatedAt: '2026-12-06T02:00:00Z',
    ...overrides,
  }
}

const fresh = badge({
  id: 8,
  code: 'BADGE_DAYS_010',
  name: '10 ngày tập',
  ruleType: 'CHECKIN_COUNT',
  threshold: 10,
  earnedCount: 0,
})

function problem(status: number, detail: string) {
  const error = new AxiosError('Request failed')
  error.response = {
    status,
    data: { status, detail },
    statusText: 'Error',
    headers: {},
    config: { headers: new AxiosHeaders() },
  }
  return error
}

function renderPage() {
  render(
    <MemoryRouter initialEntries={['/huy-hieu']}>
      <nav>
        <Link to="/huy-hieu">Huy hiệu</Link>
        <Link to="/khac">Trang khác</Link>
      </nav>
      <Routes>
        <Route path="/huy-hieu" element={<BadgeCatalogPage />} />
        <Route path="/khac" element={<p>Nội dung trang khác</p>} />
      </Routes>
    </MemoryRouter>,
  )
  return userEvent.setup()
}

const row = (code: string) => screen.findByRole('row', { name: new RegExp(code) })
// Nút đang gửi có thêm biểu tượng trong tên, nên tìm theo phần cuối tên.
const button = (scope: HTMLElement, name: string) =>
  within(scope).getByRole('button', { name: new RegExp(`${name}$`) })
const type = (scope: HTMLElement, label: string, value: string) =>
  fireEvent.change(within(scope).getByLabelText(label), { target: { value } })

beforeEach(() => {
  beginSession()
  vi.restoreAllMocks()
  vi.spyOn(gamificationApi, 'badges').mockResolvedValue([badge(), fresh])
})

describe('Danh mục huy hiệu (F19, M-19b)', () => {
  it('TC-F19.4.1-05b: đã có người đạt thì khóa loại và mốc, vẫn sửa được tên', async () => {
    const update = vi.spyOn(gamificationApi, 'updateBadge').mockResolvedValue(badge())
    const user = renderPage()
    expect(within(await row('BADGE_STREAK_07')).getByText('3')).toBeVisible()
    await user.click(button(await row('BADGE_STREAK_07'), 'Sửa'))
    const dialog = await screen.findByRole('dialog', { name: 'Sửa huy hiệu' })

    expect(within(dialog).getByRole('combobox', { name: 'Loại điều kiện' })).toBeDisabled()
    expect(within(dialog).getByLabelText('Mốc (ngày)')).toBeDisabled()
    expect(within(dialog).getByLabelText('Mã huy hiệu')).toBeDisabled()
    type(dialog, 'Tên huy hiệu', 'Tuần vàng')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu huy hiệu' }))

    expect(update).toHaveBeenCalledWith(5, {
      name: 'Tuần vàng',
      description: null,
      icon: 'fire',
      ruleType: 'STREAK',
      threshold: 7,
    })
  })

  it('TC-F19.4.1-01b: thêm huy hiệu gửi đúng các trường', async () => {
    const create = vi.spyOn(gamificationApi, 'createBadge').mockResolvedValue(badge())
    const user = renderPage()
    await row('BADGE_STREAK_07')
    await user.click(screen.getByRole('button', { name: 'Thêm huy hiệu' }))
    const dialog = await screen.findByRole('dialog', { name: 'Thêm huy hiệu' })
    type(dialog, 'Mã huy hiệu', 'BADGE_STREAK_14')
    type(dialog, 'Tên huy hiệu', 'Chuỗi 14 ngày tập')
    await user.click(within(dialog).getByRole('combobox', { name: 'Loại điều kiện' }))
    await user.click(await screen.findByTitle('Chuỗi ngày tập'))
    type(dialog, 'Mốc (ngày)', '14')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu huy hiệu' }))

    expect(create).toHaveBeenCalledWith({
      code: 'BADGE_STREAK_14',
      name: 'Chuỗi 14 ngày tập',
      description: null,
      icon: null,
      ruleType: 'STREAK',
      threshold: 14,
    })
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  })

  it('TC-F19.4.1-02b, TC-F19.4.1-08b: chặn mã sai dạng và mốc ngoài 1–365', async () => {
    const create = vi.spyOn(gamificationApi, 'createBadge').mockResolvedValue(badge())
    const user = renderPage()
    await row('BADGE_STREAK_07')
    await user.click(screen.getByRole('button', { name: 'Thêm huy hiệu' }))
    const dialog = await screen.findByRole('dialog', { name: 'Thêm huy hiệu' })
    const save = () => user.click(within(dialog).getByRole('button', { name: 'Lưu huy hiệu' }))
    type(dialog, 'Mã huy hiệu', 'badge streak')
    type(dialog, 'Tên huy hiệu', 'Thử')
    await save()
    expect(within(dialog).getByText(/Mã huy hiệu chỉ gồm chữ in hoa/)).toBeInTheDocument()

    type(dialog, 'Mã huy hiệu', 'BADGE_THU')
    await user.click(within(dialog).getByRole('combobox', { name: 'Loại điều kiện' }))
    await user.click(await screen.findByTitle('Chuỗi ngày tập'))
    for (const value of ['0', '366', '1.5']) {
      type(dialog, 'Mốc (ngày)', value)
      await save()
      expect(
        within(dialog).getByText('Mốc của huy hiệu phải từ 1 đến 365 ngày.'),
      ).toBeInTheDocument()
    }
    expect(create).not.toHaveBeenCalled()
  })

  it('TC-F19.4.1-03b: mã trùng thì form thêm còn nguyên và hiện câu của server', async () => {
    vi.spyOn(gamificationApi, 'createBadge').mockRejectedValue(
      problem(409, 'Mã huy hiệu đã tồn tại.'),
    )
    const user = renderPage()
    await row('BADGE_STREAK_07')
    await user.click(screen.getByRole('button', { name: 'Thêm huy hiệu' }))
    const dialog = await screen.findByRole('dialog', { name: 'Thêm huy hiệu' })
    type(dialog, 'Mã huy hiệu', 'BADGE_STREAK_07')
    type(dialog, 'Tên huy hiệu', 'Trùng mã')
    await user.click(within(dialog).getByRole('combobox', { name: 'Loại điều kiện' }))
    await user.click(await screen.findByTitle('Chuỗi ngày tập'))
    type(dialog, 'Mốc (ngày)', '14')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu huy hiệu' }))

    expect(await within(dialog).findByText('Mã huy hiệu đã tồn tại.')).toBeInTheDocument()
    expect(within(dialog).getByLabelText('Mã huy hiệu')).toHaveValue('BADGE_STREAK_07')
  })

  it('TC-F19.4.1-04c: trùng điều kiện thì form còn nguyên và hiện câu của server', async () => {
    vi.spyOn(gamificationApi, 'updateBadge').mockRejectedValue(
      problem(422, 'Đã có huy hiệu đang dùng với cùng điều kiện.'),
    )
    const user = renderPage()
    await user.click(button(await row('BADGE_DAYS_010'), 'Sửa'))
    const dialog = await screen.findByRole('dialog', { name: 'Sửa huy hiệu' })
    type(dialog, 'Mốc (ngày)', '1')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu huy hiệu' }))

    expect(
      await within(dialog).findByText('Đã có huy hiệu đang dùng với cùng điều kiện.'),
    ).toBeInTheDocument()
    expect(within(dialog).getByLabelText('Mốc (ngày)')).toHaveValue('1')
  })

  it('TC-F19.4.1-06b: ngừng dùng phải xác nhận; rời trang khi đang chờ thì không gửi lần hai', async () => {
    let finish!: (value: Badge) => void
    const setStatus = vi
      .spyOn(gamificationApi, 'setBadgeStatus')
      .mockReturnValue(new Promise((resolve) => (finish = resolve)))
    const user = renderPage()
    await user.click(button(await row('BADGE_STREAK_07'), 'Ngừng dùng'))
    await user.click(await screen.findByRole('button', { name: 'Xác nhận ngừng dùng' }))
    await user.click(screen.getByRole('link', { name: 'Trang khác' }))
    await user.click(screen.getByRole('link', { name: 'Huy hiệu' }))

    expect(button(await row('BADGE_STREAK_07'), 'Ngừng dùng')).toHaveClass('ant-btn-loading')
    vi.mocked(gamificationApi.badges).mockResolvedValue([badge({ status: 'INACTIVE' }), fresh])
    await act(async () => finish(badge({ status: 'INACTIVE' })))

    expect(setStatus).toHaveBeenCalledExactlyOnceWith(5, 'deactivate')
    expect(await screen.findByText('Đã ngừng dùng huy hiệu.')).toBeVisible()
    expect(button(await row('BADGE_STREAK_07'), 'Dùng lại')).toBeEnabled()
  })

  it('lọc theo trạng thái gọi API với đúng tham số', async () => {
    const user = renderPage()
    await row('BADGE_STREAK_07')
    expect(gamificationApi.badges).toHaveBeenLastCalledWith(undefined)
    await user.click(screen.getByRole('combobox', { name: 'Trạng thái' }))
    await user.click(await screen.findByTitle('Ngừng dùng'))

    await waitFor(() => expect(gamificationApi.badges).toHaveBeenLastCalledWith('INACTIVE'))
  })
})
